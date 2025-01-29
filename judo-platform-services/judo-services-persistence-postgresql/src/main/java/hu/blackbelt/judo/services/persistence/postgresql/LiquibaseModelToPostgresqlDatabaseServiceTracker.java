package hu.blackbelt.judo.services.persistence.postgresql;

/*-
 * #%L
 * JUDO Services Persistence Postgresql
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

import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.services.persistence.LiquibaseModelTrackerWithPrehook;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.Bundle;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.io.IOException;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static hu.blackbelt.judo.services.persistence.postgresql.PostgresqlConnectionTester.testConnection;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = LiquibaseModelToPostgresqlDatabaseServiceTracker.Config.class)
@Slf4j
public class LiquibaseModelToPostgresqlDatabaseServiceTracker extends LiquibaseModelTrackerWithPrehook {

    public static final String POSTGRESQL = "postgresql";
    public static final String POSTGRESQL_PREFIX = POSTGRESQL + "-";
    public static final String PAX_JDBC_DATASOURCE = "org.ops4j.datasource";
    public static final String DELEGATED_PROPERTY_KEY_PREFIX = "pax-jdbc.";

    int portNumber = 5432;

    @ObjectClassDefinition()
    public @interface Config {

        @AttributeDefinition(name = "ignoreVersionCheck", description = "Ignore current DB schema version", type = AttributeType.BOOLEAN)
        boolean ignoreVersionCheck() default false;

        @AttributeDefinition(name="databaseRetryMaxAttempts", description = "Maximum number of attempts.")
        int databaseRetryMaxAttempts() default 1000;

        @AttributeDefinition(name="databaseRetryExponentialBackoff", description = "Use exponential backoff")
        boolean databaseRetryExponentialBackoff() default true;

        @AttributeDefinition(name="databaseRetryWaitDuration", description = "Duration wait milliseconds between retry attempts. With the exponential backoff the initial wait duration")
        long databaseRetryWaitDuration() default 1000L;

        @AttributeDefinition(name="schemaRetryMaxAttempts", description = "Maximum number of attempts.")
        int schemaRetryMaxAttempts() default 1000;

        @AttributeDefinition(name="schemaRetryExponentialBackoff", description = "Use exponential backoff")
        boolean schemaRetryExponentialBackoff() default true;

        @AttributeDefinition(name="schemaRetryWaitDuration", description = "Duration wait milliseconds between retry attempts. With the exponential backoff the initial wait duration")
        long schemaRetryWaitDuration() default 1000L;

    }

    @Reference
    ConfigurationAdmin configAdmin;

    Map<String, Object> config;

    Bundle bundle;

    boolean ignoreVersionCheck = false;

    int schemaRetryMaxAttempts = 1000;

    boolean schemaRetryExponentialBackoff = true;

    long schemaRetryWaitDuration = 1000L;

    String url;

    String user;

    String password;

    private RetryRegistry retryRegistry;

    Map<LiquibaseModel, CompletableFuture> currentRetryTasks = new ConcurrentHashMap<>();

    @Activate
    protected void activate(Config config, ComponentContext componentContext,  Map<String, Object> props) {
        this.config = props;
        this.bundle = componentContext.getBundleContext().getBundle();
        ignoreVersionCheck = config.ignoreVersionCheck();
        schemaRetryMaxAttempts = config.schemaRetryMaxAttempts();
        schemaRetryExponentialBackoff = config.schemaRetryExponentialBackoff();
        schemaRetryWaitDuration = config.schemaRetryWaitDuration();
        url = (String) componentContext.getProperties().get(DELEGATED_PROPERTY_KEY_PREFIX + "url");
        user = (String) componentContext.getProperties().get(DELEGATED_PROPERTY_KEY_PREFIX + "user");
        password = (String) componentContext.getProperties().get(DELEGATED_PROPERTY_KEY_PREFIX + "password");

        retryRegistry = RetryUtil.createRetryRegistry(config.databaseRetryMaxAttempts(),
                config.databaseRetryWaitDuration(), config.databaseRetryExponentialBackoff());

        openTracker(componentContext.getBundleContext());
    }

    @Deactivate
    protected void deactivate() {
        closeTracker();
        currentRetryTasks.entrySet().forEach(e -> {
            CompletableFuture future = e.getValue();
            if (!future.isDone() && !future.isCancelled() && !future.isCompletedExceptionally()) {
                future.completeExceptionally(new RuntimeException("Postgresql connection retry task is terminated"));
                currentRetryTasks.remove(e.getKey());
            }
        });
    }

    @Override
    public void install(LiquibaseModel liquibaseModel) {
        Retry retry = retryRegistry.retry("waiting for postgresql");
        Runnable task = Retry.decorateCheckedRunnable(retry, () -> testConnection(url, user, password)).unchecked();
        RetryUtil.registerLogEventHandlers(retry);

        CompletableFuture future = CompletableFuture.runAsync(task).whenComplete((v, e) -> {
            if (e != null) {
                log.error("Could not connect to database", e);
            } else {
                createPrehookConfiguration(bundle, configAdmin, liquibaseModel, POSTGRESQL, ignoreVersionCheck,
                        schemaRetryMaxAttempts, schemaRetryExponentialBackoff, schemaRetryWaitDuration);
                createPostgresqlConfigurations(liquibaseModel);
            }
        });
        currentRetryTasks.put(liquibaseModel, future);
    }

    @Override
    public void uninstall(LiquibaseModel liquibaseModel) {
        removePrehookConfiguration(bundle, configAdmin, liquibaseModel, POSTGRESQL);
        removePostgresqlConfigurations(liquibaseModel);
        if (currentRetryTasks.containsKey(liquibaseModel)) {
            CompletableFuture future = currentRetryTasks.get(liquibaseModel);
            if (!future.isDone() && !future.isCancelled() && !future.isCompletedExceptionally()) {
                future.completeExceptionally(new RuntimeException("Postgresql connection retry task is terminated"));
                currentRetryTasks.remove(liquibaseModel);
            }
        }
    }

    @Override
    public Class<LiquibaseModel> getModelClass() {
        return LiquibaseModel.class;
    }


    private void createPostgresqlConfigurations(LiquibaseModel liquibaseModel) {


        String dataSourceName = POSTGRESQL_PREFIX + liquibaseModel.getName();
        String databaseName = liquibaseModel.getName() + "-" + liquibaseModel.getVersion();

        final Dictionary<String, Object> dataSourceConfigurationProps = new Hashtable<>();
        dataSourceConfigurationProps.put("dataSourceName", dataSourceName);
        dataSourceConfigurationProps.put("ops4j.preHook", dataSourceName );
        dataSourceConfigurationProps.put("osgi.jdbc.driver.name", "PostgreSQL JDBC Driver" );
        dataSourceConfigurationProps.put("judo.model.name", liquibaseModel.getName());

        dataSourceConfigurationProps.put(CREATED_BY, this.getClass().getName());
        portNumber++;

        final Dictionary<String, Object> props = new Hashtable<>();
        config.forEach((k, v) -> {
            if (k.startsWith(DELEGATED_PROPERTY_KEY_PREFIX)) {
                dataSourceConfigurationProps.put(k.substring(DELEGATED_PROPERTY_KEY_PREFIX.length()), v);
            }
        });

        final Configuration dataSourceConfiguration;
        try {
            dataSourceConfiguration = configAdmin.createFactoryConfiguration(
                    PAX_JDBC_DATASOURCE, "?");
            dataSourceConfiguration.update(dataSourceConfigurationProps);
        } catch (IOException e) {
            log.error("Invalid datasource name: " + dataSourceName, e);
        }
    }

    private void removePostgresqlConfigurations(LiquibaseModel liquibaseModel) {
        String dataSourceName = POSTGRESQL_PREFIX + liquibaseModel.getName();

        try {
            final Configuration[] cfgsToDelete = configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + PAX_JDBC_DATASOURCE
                            + ")(dataSourceName="
                            + dataSourceName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))");

            if (cfgsToDelete != null) {
                for (final Configuration c : cfgsToDelete) {
                    c.delete();

                    log.debug("Datasource '{}' removed.", dataSourceName);
                }
            } else {
                log.warn("No configuration found for datasource: " + dataSourceName);
            }
        } catch (InvalidSyntaxException | IOException ex) {
            log.error("Invalid datasource name: " + dataSourceName, ex);
        }

    }
}
