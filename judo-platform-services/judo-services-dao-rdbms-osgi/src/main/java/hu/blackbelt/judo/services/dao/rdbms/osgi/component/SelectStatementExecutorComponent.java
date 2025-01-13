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

import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.MetricsCollector;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsParameterMapper;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsResolver;
import hu.blackbelt.judo.runtime.core.dao.rdbms.executors.SelectStatementExecutor;
import hu.blackbelt.judo.runtime.core.dao.rdbms.query.RdbmsBuilder;
import hu.blackbelt.judo.runtime.core.query.QueryFactory;
import hu.blackbelt.judo.tatami.core.TransformationTraceService;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE,
        immediate = true)
@Designate(ocd = RdbmsDaoComponent.Config.class)
@NoArgsConstructor
@Slf4j
public class SelectStatementExecutorComponent<ID> {

    @ObjectClassDefinition()
    public @interface Config {

        @AttributeDefinition(name = "chunkSize", description = "Chunk size to retrieve data from database")
        int chunkSize() default 1000;

        @AttributeDefinition(name = "maximumRecursionCount", description = "Maximum recursion count.")
        int maximumRecursionCount() default 3;

    }

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    RdbmsModel rdbmsModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    RdbmsResolver rdbmsResolver;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierProvider identifierProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataTypeManager dataTypeManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    MetricsCollector metricsCollector;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    QueryFactory queryFactory;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    RdbmsBuilder rdbmsBuilder;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    RdbmsParameterMapper rdbmsParameterMapper;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    TransformationTraceService transformationTraceService;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        SelectStatementExecutor<ID> selectStatementExecutor = SelectStatementExecutor.<ID>builder()
                .asmModel(asmModel)
                .rdbmsModel(rdbmsModel)
                .rdbmsResolver(rdbmsResolver)
                .identifierProvider(identifierProvider)
                .dataTypeManager(dataTypeManager)
                .metricsCollector(metricsCollector)
                .queryFactory(queryFactory)
                .rdbmsBuilder(rdbmsBuilder)
                .rdbmsParameterMapper(rdbmsParameterMapper)
                .transformationTraceService(transformationTraceService)
                .chunkSize(config.chunkSize())
                .maximumRecursionCount(config.maximumRecursionCount())
                .build();

        serviceRegistration = componentContext.getBundleContext().registerService(
                SelectStatementExecutor.class,
                selectStatementExecutor,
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
