package hu.blackbelt.judo.services.persistence;

/*-
 * #%L
 * JUDO Services Persistence
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.rdbms.runtime.CheckRdbmsModelCompatibility;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.rdbms.schema.modelstore.ModelStoreRepository;
import hu.blackbelt.judo.rdbms.schema.modelstore.ModelVersion;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.osgi.liquibase.BundleResourceAccessor;
import hu.blackbelt.osgi.liquibase.LiquibaseExecutor;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.LiquibaseException;
import lombok.extern.slf4j.Slf4j;
import org.ops4j.pax.jdbc.hook.PreHook;
import org.osgi.framework.Bundle;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import javax.sql.DataSource;
import java.io.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static com.diogonunes.jcolor.Ansi.colorize;
import static com.diogonunes.jcolor.Attribute.RED_TEXT;
import static hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModelStreamProvider.getStreamFromLiquibaseModel;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.LoadArguments.rdbmsLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModelStreamProvider.getStreamsFromRdbmsModel;
import static hu.blackbelt.judo.meta.rdbmsDataTypes.support.RdbmsDataTypesModelResourceSupport.registerRdbmsDataTypesMetamodel;
import static hu.blackbelt.judo.meta.rdbmsNameMapping.support.RdbmsNameMappingModelResourceSupport.registerRdbmsNameMappingMetamodel;
import static hu.blackbelt.judo.meta.rdbmsRules.support.RdbmsTableMappingRulesModelResourceSupport.registerRdbmsTableMappingRulesMetamodel;
import static hu.blackbelt.judo.rdbms.schema.modelstore.VersionFactory.createVersion;
import static hu.blackbelt.judo.tatami.core.AnsiColor.colorize;

@Slf4j
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
public class LiquibaseModelDataSourcePrehook implements PreHook {
    public static final String CREATED_BY = ".__createdBy";

    public static final String JUDO_MODEL_VERSIONS = "JUDO_MODEL_VERSIONS";
    public static final String RDBMS_MODEL_TYPE = "rdbms";

    @Reference
    private LiquibaseModel liquibaseModel;

    @Reference
    private RdbmsModel rdbmsModel;

    private String dialect;

    @Reference
    private LiquibaseExecutor liquibaseExecutor;

    @Reference
    ConfigurationAdmin configAdmin;

    private boolean ignoreVersionCheck = false;

    private int schemaRetryMaxAttempts = 1000;

    private boolean schemaRetryExponentialBackoff = true;

    private long schemaRetryWaitDuration = 1000L;

    Bundle modelStoreInitScriptBundle;

    private ServiceRegistration<SchemaIsReady> schemaIsReady;

    Map<DataSource, CompletableFuture> currentRetryTasks = new ConcurrentHashMap<>();

    private RetryRegistry retryRegistry;

    private ComponentContext componentContext;

    @Activate
    public void activate(ComponentContext contextPar) {
        componentContext = contextPar;
        dialect = (String) componentContext.getProperties().get("dialect");
        if (dialect == null || dialect.trim().equals("")) {
            throw new IllegalArgumentException("dialect is not defined");
        }

        Object ignoreVersionCheckO = componentContext.getProperties().get("ignoreVersionCheck");
        if (ignoreVersionCheckO instanceof Boolean) {
            ignoreVersionCheck = (Boolean) ignoreVersionCheckO;
        }
        if (ignoreVersionCheckO instanceof String) {
            if (ignoreVersionCheckO == null || ((String) ignoreVersionCheckO).trim().equals("")) {
                ignoreVersionCheck = false;
            } else if (ignoreVersionCheckO.equals("true")) {
                ignoreVersionCheck = true;
            }
        }

        Object schemaRetryMaxAttempts0 = componentContext.getProperties().get("schemaRetryMaxAttempts");
        if (schemaRetryMaxAttempts0 instanceof Integer) {
            schemaRetryMaxAttempts = (Integer) schemaRetryMaxAttempts0;
        }
        Object schemaRetryExponentialBackoff0 = componentContext.getProperties().get("schemaRetryExponentialBackoff");
        if (schemaRetryExponentialBackoff0 instanceof Boolean) {
            schemaRetryExponentialBackoff = (Boolean) schemaRetryExponentialBackoff0;
        }
        Object schemaRetryWaitDuration0 = componentContext.getProperties().get("schemaRetryWaitDuration");
        if (schemaRetryWaitDuration0 instanceof Long) {
            schemaRetryWaitDuration = (Long) schemaRetryWaitDuration0;
        }

        String modelStoreInitScriptBundleSymbolicName = (String) componentContext.getProperties().get("modelStoreInitScriptBundleSymbolicName");
        if (modelStoreInitScriptBundleSymbolicName == null || modelStoreInitScriptBundleSymbolicName.trim().equals("")) {
            throw new IllegalArgumentException("modelStoreInitScriptBundleSymbolicName is not defined");
        }
        modelStoreInitScriptBundle = Arrays.stream(componentContext.getBundleContext()
                .getBundles()).filter(b -> b.getSymbolicName().equals(modelStoreInitScriptBundleSymbolicName))
                .findFirst().orElseThrow(() -> new IllegalStateException("Bundle " + modelStoreInitScriptBundleSymbolicName + " not found"));

        retryRegistry = RetryUtil.createRetryRegistry(schemaRetryMaxAttempts, schemaRetryWaitDuration, schemaRetryExponentialBackoff);

    }

    @Deactivate
    public void deactivate() {
        removeModelStoreVersionSaveTrackerConfiguration();
        if (schemaIsReady != null) {
            try {
                schemaIsReady.unregister();
            } catch (IllegalStateException e) {
                if (!e.getMessage().startsWith("Service already unregistered")) {
                    throw e;
                }
            }
            schemaIsReady = null;
        }
        currentRetryTasks.entrySet().forEach(e -> {
            CompletableFuture future = e.getValue();
            if (!future.isDone() && !future.isCancelled() && !future.isCompletedExceptionally()) {
                future.completeExceptionally(new RuntimeException("Compatibility model retry task is terminated"));
                currentRetryTasks.remove(e.getKey());
            }
        });
    }

    @Override
    public void prepare(DataSource dataSource) throws SQLException {

        try (Connection connection = dataSource.getConnection()) {
            JdbcConnection jdbcConnection = new JdbcConnection(connection);
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(jdbcConnection);
            database.setConnection(jdbcConnection);

            if (ignoreVersionCheck) {
                LiquibaseVersionUpdate.executeModel(liquibaseModel, database);

                schemaIsReady();
                return;
            }

            executeLiquibaseScript(database,
                    "liquibase/" + dialect + "-model-store-changelog.xml", modelStoreInitScriptBundle,
                    ImmutableMap.of("table-name", JUDO_MODEL_VERSIONS)
            );

            ModelStoreRepository modelStoreRepository = new ModelStoreRepository(dataSource, JUDO_MODEL_VERSIONS);

            // Check latest version
            Optional<ModelVersion> modelVersion = modelStoreRepository.getLatestModelVersion(liquibaseModel.getName());
            RdbmsModel rdbmsModelInDatabase = null;

            if (modelVersion.isEmpty()) {
                LiquibaseVersionUpdate.executeModel(liquibaseModel, database);

                modelStoreRepository.addVersion(
                        ModelVersion.buildVersion()
                                .modelName(liquibaseModel.getName())
                                .version(createVersion(liquibaseModel.getVersion()))
                                .addEntry(ModelVersion.ModelEntry.buildEntry()
                                        .modelType("rdbms")
                                        .data(getStreamsFromRdbmsModel(rdbmsModel))
                                        .build())
                                .addEntry(ModelVersion.ModelEntry.buildEntry()
                                        .modelType("liquibase")
                                        .data(getStreamFromLiquibaseModel(liquibaseModel))
                                        .build())
                                .build()
                );
                createModelStoreVersionSaveTrackerConfiguration(liquibaseModel.getVersion());
                schemaIsReady();
            } else {
                Retry retry = retryRegistry.retry("Waiting for compatibility schema model");
                Runnable task = Retry.decorateCheckedRunnable(retry, () -> checkModelIsIdentical(modelStoreRepository, liquibaseModel, rdbmsModel, dialect)).unchecked();
                RetryUtil.registerLogEventHandlers(retry);

                CompletableFuture future = CompletableFuture
                        .runAsync(task).whenComplete((v, e) -> {
                            switch (classifyCompletion(e)) {
                                case READY:
                                    schemaIsReady();
                                    break;
                                case CHECK_COULD_NOT_RUN:
                                    log.error(CHECK_COULD_NOT_RUN_MESSAGE, e);
                                    break;
                                default:
                                    log.error(NO_COMPATIBLE_SCHEMA_MESSAGE, e);
                                    break;
                            }
                        });
                currentRetryTasks.put(dataSource, future);
            }
        } catch (LiquibaseException e) {
            log.error("Could not execute liquibase script", e);
        }

    }

    static final String CHECK_COULD_NOT_RUN_MESSAGE = "RDBMS schema compatibility check could not run";
    static final String NO_COMPATIBLE_SCHEMA_MESSAGE = "Could not find compatible schema model";

    /**
     * Outcome of the asynchronous schema compatibility check.
     */
    enum CheckOutcome {
        /** The check finished without failure: the schema is ready. */
        READY,
        /** The check itself failed with an {@link Error} (linkage problem, missing class, ...): no decision was made. */
        CHECK_COULD_NOT_RUN,
        /** The check ran and found no compatible schema model. */
        NO_COMPATIBLE_SCHEMA
    }

    /**
     * Sorts the completion cause of the compatibility check. The first matching rule wins:
     * <ol>
     *     <li>{@code null}: ready;</li>
     *     <li>any {@link Error} anywhere in the cause chain (also inside a {@code CompletionException}
     *     or an {@code IllegalStateException}): the check could not run;</li>
     *     <li>otherwise: no compatible schema model.</li>
     * </ol>
     */
    static CheckOutcome classifyCompletion(Throwable cause) {
        if (cause == null) {
            return CheckOutcome.READY;
        }
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable t = cause; t != null && visited.add(t); t = t.getCause()) {
            if (t instanceof Error) {
                return CheckOutcome.CHECK_COULD_NOT_RUN;
            }
        }
        return CheckOutcome.NO_COMPATIBLE_SCHEMA;
    }

    private void schemaIsReady() {
        Dictionary<String, Object> props = new Hashtable<>();
        props.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, liquibaseModel.getName());
        schemaIsReady = componentContext.getBundleContext().registerService(SchemaIsReady.class, new SchemaIsReady() {}, props);
    }

    private void checkModelIsIdentical(ModelStoreRepository modelStoreRepository, LiquibaseModel liquibaseModel, RdbmsModel rdbmsModel, String dialect) throws SQLException {
        // Check latest version
        Optional<ModelVersion> modelVersion = modelStoreRepository.getLatestModelVersion(liquibaseModel.getName());

        if (modelVersion.isPresent()) {
            try {
                RdbmsModel rdbmsModelInDatabase = RdbmsModel.buildRdbmsModel()
                        .build();

                // The RDBMS model resourceset have to know the mapping models
                registerRdbmsNameMappingMetamodel(rdbmsModelInDatabase.getResourceSet());
                registerRdbmsDataTypesMetamodel(rdbmsModelInDatabase.getResourceSet());
                registerRdbmsTableMappingRulesMetamodel(rdbmsModelInDatabase.getResourceSet());

                rdbmsModelInDatabase.loadResource(rdbmsLoadArgumentsBuilder()
                        .inputStream(modelVersion.get().getEntryByModelType(RDBMS_MODEL_TYPE).getData())
                        .build());

                StringBuilder report = new StringBuilder();
                if (!CheckRdbmsModelCompatibility.isRdbmsModelIdentical(rdbmsModelInDatabase, rdbmsModel, dialect, report, true)) {
                    throw new IllegalStateException("There are RDBMS model changes which have not been applied to database\n\n" + colorize(report.toString(), RED_TEXT()));
                }
            } catch (IOException e) {
                throw new IllegalStateException("Could not load RDBMS model", e);
            } catch (RdbmsModel.RdbmsValidationException e) {
                throw new IllegalStateException("Invalid RDBMS model", e);
            }
        }
    }


    public void createModelStoreVersionSaveTrackerConfiguration(String version) {
        final Dictionary<String, Object> modelStoreVersionSaveTrackerConfigurationProps = new Hashtable<>();
        modelStoreVersionSaveTrackerConfigurationProps.put("dataSource.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + liquibaseModel.getName() + ")");
        modelStoreVersionSaveTrackerConfigurationProps.put("name", liquibaseModel.getName());
        modelStoreVersionSaveTrackerConfigurationProps.put("version", version);
        modelStoreVersionSaveTrackerConfigurationProps.put("table", JUDO_MODEL_VERSIONS);
        modelStoreVersionSaveTrackerConfigurationProps.put(CREATED_BY, this.getClass().getName());

        final Configuration modelStoreVersionSaveTrackerConfiguration;
        try {
            modelStoreVersionSaveTrackerConfiguration = configAdmin.createFactoryConfiguration(
                    ModelStoreVersionSaveTracker.class.getName(), "?");
            modelStoreVersionSaveTrackerConfiguration.update(modelStoreVersionSaveTrackerConfigurationProps);
        } catch (IOException e) {
            log.error("Invalid name: " + liquibaseModel.getName(), e);
        }
    }

    public void removeModelStoreVersionSaveTrackerConfiguration() {
        try {
            final Configuration[] cfgsToDelete = configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + ModelStoreVersionSaveTracker.class.getName()
                            + ")("
                            + "name=" + liquibaseModel.getName() + ")("
                            + CREATED_BY + "=" + this.getClass().getName() + "))");

            if (cfgsToDelete != null) {
                for (final Configuration c : cfgsToDelete) {
                    c.delete();

                    log.debug("ModelStoreVersionSaveTracker '{}' removed.", liquibaseModel.getName());
                }
            } else {
                log.warn("No configuration found for ModelStoreVersionSaveTracker: " + liquibaseModel.getName());
            }
        } catch (InvalidSyntaxException | IOException ex) {
            log.error("Invalid syntax: " + liquibaseModel.getName(), ex);
        }
    }


    public void executeLiquibaseScript(Database database, String scriptPathInBundle, Bundle scriptBundle, Map<String, Object> parameters) throws LiquibaseException {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(LiquibaseExecutor.class.getClassLoader());

        try {
            BundleResourceAccessor bundleResourceAccessor = new BundleResourceAccessor(scriptBundle);
            final Liquibase liquibase = new Liquibase(scriptPathInBundle, bundleResourceAccessor, database);

            if (parameters != null) {
                parameters.entrySet().stream().forEach(e ->
                        liquibase.setChangeLogParameter(e.getKey(), e.getValue())
                );
            }
            log.info("Processing: {}", scriptPathInBundle);
            liquibase.update((String) null);
        } catch (LiquibaseException e) {
            throw e;
        } catch (Exception e) {
        } finally {
            try {
                Thread.currentThread().setContextClassLoader(classLoader);
            } catch (Exception e) {
            }
        }
    }
}
