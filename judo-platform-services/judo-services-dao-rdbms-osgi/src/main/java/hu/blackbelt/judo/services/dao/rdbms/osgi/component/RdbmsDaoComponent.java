package hu.blackbelt.judo.services.dao.rdbms.osgi.component;

/*-
 * #%L
 * JUDO Services RDBMS Data Access Objects (for OSGi runtime)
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

import hu.blackbelt.judo.dao.api.DAO;
import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.dispatcher.api.Context;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.runtime.core.MetricsCollector;
import hu.blackbelt.judo.runtime.core.dao.core.collectors.InstanceCollector;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsDAOImpl;
import hu.blackbelt.judo.runtime.core.dao.rdbms.executors.ModifyStatementExecutor;
import hu.blackbelt.judo.runtime.core.dao.rdbms.executors.SelectStatementExecutor;
import hu.blackbelt.judo.runtime.core.query.QueryFactory;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import javax.sql.DataSource;
import java.util.Hashtable;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE,
        immediate = true)
@Designate(ocd = RdbmsDaoComponent.Config.class)
@NoArgsConstructor
@Slf4j
public class RdbmsDaoComponent<ID>  {
    ServiceRegistration serviceRegistration = null;


    @ObjectClassDefinition()
    public @interface Config {

        @AttributeDefinition(name = "optimisticLockEnabled", description = "Optimistic lock enabled")
        boolean optimisticLockEnabled() default true;

        @AttributeDefinition(name = "markSelectedRangeItems", description = "Mark already selected (persisted) items by range operation call")
        boolean markSelectedRangeItems() default false;
    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataSource dataSource;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierProvider<ID> identifierProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    Context context;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @Setter
    @Getter
    MetricsCollector metricsCollector;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @Setter
    @Getter
    InstanceCollector instanceCollector;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @Setter
    @Getter
    SelectStatementExecutor selectStatementExecutor;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @Setter
    @Getter
    ModifyStatementExecutor modifyStatementExecutor;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @Setter
    @Getter
    QueryFactory queryFactory;


    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        RdbmsDAOImpl rdbmsDAO = RdbmsDAOImpl.<ID>builder()
                .dataSource(dataSource)
                .asmModel(asmModel)
                .identifierProvider(identifierProvider)
                .context(context)
                .metricsCollector(metricsCollector)
                .instanceCollector(instanceCollector)
                .selectStatementExecutor(selectStatementExecutor)
                .modifyStatementExecutor(modifyStatementExecutor)
                .queryFactory(queryFactory)
                .optimisticLockEnabled(config.optimisticLockEnabled())
                .markSelectedRangeItems(config.markSelectedRangeItems())
                .build();

        serviceRegistration = componentContext.getBundleContext().registerService(
                DAO.class,
                rdbmsDAO,
                componentContext.getProperties());
    }

    @Deactivate
    public void deactivate() {
        if (serviceRegistration != null) {
            try {
                serviceRegistration.unregister();
            } catch (Exception e) {
            }
        }
    }
}
