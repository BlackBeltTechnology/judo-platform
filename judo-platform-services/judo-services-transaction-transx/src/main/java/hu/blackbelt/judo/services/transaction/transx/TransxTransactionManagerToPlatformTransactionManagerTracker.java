package hu.blackbelt.judo.services.transaction.transx;

/*-
 * #%L
 * JUDO Services PAX Transaction Transx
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
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.util.tracker.ServiceTracker;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.jta.JtaTransactionManager;

import javax.sql.DataSource;
import javax.transaction.TransactionManager;
import javax.transaction.UserTransaction;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Map;


@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class TransxTransactionManagerToPlatformTransactionManagerTracker {

    public static final String CREATED_BY = ".__createdBy";
    public static final String MODEL_NAME = "judo.model.name";
    public static final String DAO_DATASOURCE_NAME = "dao.datasource.name";

    private ComponentContext componentContext;
    private ManagedDaoDataSourceTracker managedDaoDataSourceTracker;

    private final Map<String, ServiceRegistration<PlatformTransactionManager>> platformTransactionManagerByModelName = Maps.newConcurrentMap();

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    private TransactionManager transactionManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    private UserTransaction userTransaction;

    @Activate
    protected void activate(ComponentContext contextPar) {
        componentContext = contextPar;
        managedDaoDataSourceTracker = new ManagedDaoDataSourceTracker(contextPar.getBundleContext());
        managedDaoDataSourceTracker.open(true);
    }

    @Deactivate
    protected void deactivate() {
        managedDaoDataSourceTracker.close();
    }


    private synchronized void addDataSourceTransactionManager(String modelName, DataSource dataSource) {

        PlatformTransactionManager platformTransactionManager =
                new JtaTransactionManager(userTransaction, transactionManager);

        final Dictionary<String, Object> platformTransactionManagerConfiguration = new Hashtable<>();
        platformTransactionManagerConfiguration.put(CREATED_BY, this.getClass().getName());
        platformTransactionManagerConfiguration.put(MODEL_NAME, modelName);

        platformTransactionManagerByModelName.put(modelName,
                componentContext.getBundleContext()
                        .registerService(PlatformTransactionManager.class, platformTransactionManager, platformTransactionManagerConfiguration));
    }

    private synchronized void removeDataSourceTransactionManager(String modelName) {
        ServiceRegistration registration = platformTransactionManagerByModelName.get(modelName);
        platformTransactionManagerByModelName.remove(modelName);

        try {
            registration.unregister();
        } catch (IllegalStateException e) {
            if (!e.getMessage().startsWith("Service already unregistered")) {
                throw e;
            }
        }
    }

    public class ManagedDaoDataSourceTracker extends ServiceTracker<DataSource, DataSource> {
        public ManagedDaoDataSourceTracker(BundleContext context) {
            super(context, DataSource.class, null);
        }

        @Override
        public DataSource addingService(ServiceReference<DataSource> serviceReference) {
            DataSource instance = super.addingService(serviceReference);
            if (serviceReference.getProperty(DAO_DATASOURCE_NAME) != null) {
                String modelName = serviceReference.getProperty(DAO_DATASOURCE_NAME).toString();
                addDataSourceTransactionManager(modelName, instance);
            }
            return instance;
        }

        @Override
        public void removedService(ServiceReference<DataSource> serviceReference, DataSource service) {
            if (serviceReference.getProperty(DAO_DATASOURCE_NAME) != null) {
                String modelName = serviceReference.getProperty(DAO_DATASOURCE_NAME).toString();
                removeDataSourceTransactionManager(modelName);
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
