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

import com.google.common.collect.Maps;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.persistence.postgresql.component.PostgresqlPersistenceIsReadyRegistratorComponent;
import hu.blackbelt.judo.services.transaction.api.ManagedDatasourceFactory;
import hu.blackbelt.osgi.liquibase.LiquibaseExecutor;
import liquibase.exception.LiquibaseException;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.util.tracker.ServiceTracker;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Map;


@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class ModelDataSourcePostgresqlInitTracker {

    public static final String CREATED_BY = ".__createdBy";
    public static final String MANAGED_DATASOURCE_NAME = "managed.datasource.name";
    public static final String MANAGED_DATASOURCE_DIALECT = "managed.datasource.dialect";

    public static final String DAO_DATASOURCE_NAME = "dao.datasource.name";
    public static final String DAO_DATASOURCE_DIALECT = "dao.datasource.dialect";

    private ComponentContext componentContext;
    private ModelDataSourceTracker modelDataSourceTracker;

    private final Map<String, ServiceRegistration<DataSource>> managedDataSourceByModelName = Maps.newConcurrentMap();

    @Reference
    LiquibaseExecutor liquibaseExecutor;

    @Reference
    ManagedDatasourceFactory managedDatasourceFactory;

    @Reference
    ConfigurationAdmin configAdmin;

    @Activate
    protected void activate(ComponentContext contextPar) {
        componentContext = contextPar;
        modelDataSourceTracker = new ModelDataSourceTracker(contextPar.getBundleContext());
        modelDataSourceTracker.open(true);
    }

    @Deactivate
    protected void deactivate() {
        modelDataSourceTracker.close();
    }

    public void install(String modelName, DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            liquibaseExecutor.executeLiquibaseScript(connection, "liquibase/postgresql-init-changelog.xml", componentContext.getBundleContext().getBundle());
            addDatasources(modelName, dataSource);
            createPostgresqlSchemaIsReadyConfigurations(modelName);
        } catch (SQLException | LiquibaseException e) {
            log.error("Could not execute liquibase script", e);
        }
    }

    public void uninstall(String modelName, DataSource dataSource) {
        removePostgresqlSchemaIsReadyConfigurations(modelName);
        removeDatasources(modelName);
    }

    private void createPostgresqlSchemaIsReadyConfigurations(String modelName) {

        final Dictionary<String, Object> props = new Hashtable<>();
        props.put(CREATED_BY, this.getClass().getName());
        props.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, modelName);
        props.put("SchemaIsReady.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + modelName + ")");

        final Configuration schemaReadyConfiguration;
        try {
            schemaReadyConfiguration = configAdmin.createFactoryConfiguration(
                    PostgresqlPersistenceIsReadyRegistratorComponent.class.getName(), "?");
            schemaReadyConfiguration.update(props);
        } catch (IOException e) {
            log.error("Invalid PostgresqlPersistenceIsReadyRegistratorComponent name: " + modelName, e);
        }
    }

    private void removePostgresqlSchemaIsReadyConfigurations(String modelName) {
        try {
            final Configuration[] cfgsToDelete = configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + PostgresqlPersistenceIsReadyRegistratorComponent.class.getName()
                            + ")(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))");

            if (cfgsToDelete != null) {
                for (final Configuration c : cfgsToDelete) {
                    c.delete();

                    log.debug("PostgresqlPersistenceIsReadyRegistratorComponent '{}' removed.", modelName);
                }
            } else {
                log.warn("No configuration found for PostgresqlPersistenceIsReadyRegistratorComponent: " + modelName);
            }
        } catch (InvalidSyntaxException | IOException ex) {
            log.error("Invalid PostgresqlPersistenceIsReadyRegistratorComponent name: " + modelName, ex);
        }
    }


    private synchronized void addDatasources(String modelName, DataSource dataSource) {

        DataSource managedDs = managedDatasourceFactory.create(dataSource, modelName + "-managed");

        final Dictionary<String, Object> managedDatasourceConfiguration = new Hashtable<>();
        managedDatasourceConfiguration.put(CREATED_BY, this.getClass().getName());
        managedDatasourceConfiguration.put(MANAGED_DATASOURCE_NAME, modelName);
        managedDatasourceConfiguration.put(MANAGED_DATASOURCE_DIALECT, "postgresql");
        managedDatasourceConfiguration.put(DAO_DATASOURCE_NAME, modelName);
        managedDatasourceConfiguration.put(DAO_DATASOURCE_DIALECT, "postgresql");

        managedDataSourceByModelName.put(modelName,
                componentContext.getBundleContext()
                        .registerService(DataSource.class, managedDs, managedDatasourceConfiguration));
    }

    private synchronized void removeDatasources(String modelName) {
        ServiceRegistration registration = managedDataSourceByModelName.get(modelName);
        managedDataSourceByModelName.remove(modelName);

        try {
            registration.unregister();
        } catch (IllegalStateException e) {
            if (!e.getMessage().startsWith("Service already unregistered")) {
                throw e;
            }
        }
    }

    public class ModelDataSourceTracker extends ServiceTracker<DataSource, DataSource> {
        public ModelDataSourceTracker(BundleContext context) {
            super(context, DataSource.class, null);
        }

        @Override
        public DataSource addingService(ServiceReference<DataSource> serviceReference) {
            DataSource instance = super.addingService(serviceReference);
            if (serviceReference.getProperty(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY) != null) {
                String modelName = serviceReference.getProperty(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY).toString();
                install(modelName, instance);
            }
            return instance;
        }

        @Override
        public void removedService(ServiceReference<DataSource> serviceReference, DataSource service) {
            if (serviceReference.getProperty(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY) != null) {
                String modelName = serviceReference.getProperty(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY).toString();
                uninstall(modelName, service);
            }
            super.removedService(serviceReference, service);
        }

        @Override
        public void modifiedService(ServiceReference<DataSource> serviceReference,
                                    DataSource service) {
            super.modifiedService(serviceReference, service);
        }

    }
}
