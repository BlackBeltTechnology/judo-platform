package hu.blackbelt.judo.services.persistence.hsqldb;

/*-
 * #%L
 * JUDO Services Persistence HSQLDB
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

import java.io.File;
import java.io.IOException;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Map;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker.Config.class)
@Slf4j
public class LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker extends LiquibaseModelTrackerWithPrehook {

    public static final String HSQLDB_SERVER_PID =
            "hu.blackbelt.judo.services.hsqldb.server.HsqldbServer";
    public static final String HSQLDB = "hsqldb";
    public static final String HSQLDB_PREFIX = HSQLDB + "-";
    public static final String DELEGATED_PROPERTY_KEY_PREFIX = "pax-jdbc.";

    int portNumber = 30000;

    @ObjectClassDefinition()
    public @interface Config {

        @AttributeDefinition(name = "ignoreVersionCheck", description = "Ignore current DB schema version", type = AttributeType.BOOLEAN)
        boolean ignoreVersionCheck() default false;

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

    boolean ignoreVersionCheck = true;

    int schemaRetryMaxAttempts = 1000;

    boolean schemaRetryExponentialBackoff = true;

    long schemaRetryWaitDuration = 1000L;

    @Activate
    protected void activate(Config config, ComponentContext componentContext, Map<String, Object> props) {
        this.bundle = componentContext.getBundleContext().getBundle();
        this.config = props;
        ignoreVersionCheck = config.ignoreVersionCheck();
        schemaRetryMaxAttempts = config.schemaRetryMaxAttempts();
        schemaRetryExponentialBackoff = config.schemaRetryExponentialBackoff();
        schemaRetryWaitDuration = config.schemaRetryWaitDuration();
        openTracker(componentContext.getBundleContext());
    }

    @Deactivate
    protected void deactivate() {
        closeTracker();
    }

    @Override
    public void install(LiquibaseModel liquibaseModel) {
        createHsqldbServerConfigurations(liquibaseModel);
        createPrehookConfiguration(bundle, configAdmin, liquibaseModel, HSQLDB, ignoreVersionCheck,
                schemaRetryMaxAttempts, schemaRetryExponentialBackoff, schemaRetryWaitDuration);
        portNumber++;
    }

    @Override
    public void uninstall(LiquibaseModel liquibaseModel) {
        removePrehookConfiguration(bundle, configAdmin, liquibaseModel, HSQLDB);
        removeHsqldbServerConfigurations(liquibaseModel);
    }

    @Override
    public Class<LiquibaseModel> getModelClass() {
        return LiquibaseModel.class;
    }



    private void createHsqldbServerConfigurations(LiquibaseModel liquibaseModel) {

        String dataSourceName = HSQLDB_PREFIX + liquibaseModel.getName();
        String databaseName = liquibaseModel.getName() + "-" + liquibaseModel.getVersion();

        final Dictionary<String, Object> dataSourceConfigurationProps = new Hashtable<>();
        dataSourceConfigurationProps.put("dataSourceName", dataSourceName);
        dataSourceConfigurationProps.put("databaseName", databaseName);
        dataSourceConfigurationProps.put("databasePath", HSQLDB + File.separator + databaseName + File.separator + System.currentTimeMillis() + File.separator + "db");
        dataSourceConfigurationProps.put("port", Integer.valueOf(portNumber));
        dataSourceConfigurationProps.put("pax-jdbc.ops4j.preHook", dataSourceName );
        dataSourceConfigurationProps.put("pax-jdbc.osgi.jdbc.driver.name", "org.hsqldb.hsqldb-native" );
        dataSourceConfigurationProps.put("pax-jdbc.url", "jdbc:hsqldb:hsql://localhost:" + portNumber + "/" + databaseName);
        dataSourceConfigurationProps.put("pax-jdbc.databaseName", databaseName);
        dataSourceConfigurationProps.put("pax-jdbc.user", "sa");
        dataSourceConfigurationProps.put("pax-jdbc.judo.model.name", liquibaseModel.getName());

        config.forEach((k, v) -> {
            if (k.startsWith(DELEGATED_PROPERTY_KEY_PREFIX)) {
                dataSourceConfigurationProps.put(k, v);
            }
        });

        dataSourceConfigurationProps.put(CREATED_BY, this.getClass().getName());

        final Configuration dataSourceConfiguration;
        try {
            dataSourceConfiguration = configAdmin.createFactoryConfiguration(
                    HSQLDB_SERVER_PID, "?");
            dataSourceConfiguration.update(dataSourceConfigurationProps);
        } catch (IOException e) {
            log.error("Invalid datasource name: " + dataSourceName, e);
        }
    }

    private void removeHsqldbServerConfigurations(LiquibaseModel liquibaseModel) {
        String dataSourceName = HSQLDB_PREFIX + liquibaseModel.getName();

        try {
            final Configuration[] cfgsToDelete = configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + HSQLDB_SERVER_PID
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
