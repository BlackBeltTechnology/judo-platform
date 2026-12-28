package hu.blackbelt.judo.services.dao.rdbms.osgi;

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

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentConfigurator;
import hu.blackbelt.judo.services.dao.rdbms.osgi.component.*;
import lombok.extern.slf4j.Slf4j;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Option;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.*;

import static com.google.common.base.Preconditions.checkArgument;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        TrackerBasedComponentActivator.SOURCE_TYPE_PROPERTY_KEY + "=hu.blackbelt.judo.meta.asm.runtime.AsmModel"
})
@Slf4j
public class SingleDatasourceRdbmsDaoActivator implements TrackerBasedComponentConfigurator<AsmModel> {

    public static final String ASM_MODEL_NAME = "name";
    public static final String DAO_DATASOURCE_NAME = "dao.datasource.name";
    public static final String HU_BLACKBELT_JUDO_SERVICES_PERSISTENCE_COMPONENT_SINGLE_DATASOURCE_PERSISTENCE_READY_COMPONENT = "hu.blackbelt.judo.services.persistence.component.SingleDatasourcePersistenceReadyComponent";

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Target model dataSource name", type = AttributeType.STRING)
        String targetDatasourceModelName() default "";

        @AttributeDefinition(name = "Enabled optimistic lock", type = AttributeType.BOOLEAN)
        boolean optimisticLockEnabled() default true;

        @AttributeDefinition(name = "chunkSize", description = "Chunk size to retrieve data from database")
        int chunkSize() default 1000;

        @AttributeDefinition(name = "maximumRecursionCount", description = "Maximum recursion count.")
        int maximumRecursionCount() default 3;

        @AttributeDefinition(name = "queryModelMode", description = "How the query model of a model is obtained: auto (restore the persisted query model of the model bundle when it is usable, otherwise build it), load (restore it, fail when it cannot be used) or build (always build it).",
                options = {
                        @Option(label = "auto", value = "auto"),
                        @Option(label = "load", value = "load"),
                        @Option(label = "build", value = "build")
                })
        String queryModelMode() default "auto";

    }

    private static final Map<String, Collection<String>> PIDS = ImmutableMap.<String, Collection<String>>builder()
            .put(RdbmsDaoComponent.class.getName(), Collections.emptySet())
            .put(RdbmsInstanceCollectorComponent.class.getName(), Collections.emptySet())
            .put(RdbmsResolverComponent.class.getName(), Collections.emptySet())
            .put(QueryFactoryComponent.class.getName(), Collections.singleton(QueryFactoryComponent.QUERY_MODEL_MODE))
            .put(SelectStatementExecutorComponent.class.getName(), Arrays.asList("chunkSize", "maximumRecursionCount"))
            .put(ModifyStatementExecutorComponent.class.getName(), Collections.emptySet())
            .put(RdbmsBuilderComponent.class.getName(), Arrays.asList("zoneId"))
            .put(HU_BLACKBELT_JUDO_SERVICES_PERSISTENCE_COMPONENT_SINGLE_DATASOURCE_PERSISTENCE_READY_COMPONENT, Collections.emptySet())
            .build();

    private Map<String, Object> props = new HashMap<>();

    Config config;

    @Activate
    void start(final Config config, final Map<String, Object> props) {
        this.props = props;
        this.config = config;
    }

    @Override
    public String getTargetNamePropertyKey(String pid) {
        return ASM_MODEL_NAME;
    }

    @Override
    public Collection<String> getPIDs(AsmModel instance) {
        final Set<String> pids = new HashSet<>(PIDS.keySet());
        if (config.targetDatasourceModelName().trim().isBlank()) {
            pids.remove(HU_BLACKBELT_JUDO_SERVICES_PERSISTENCE_COMPONENT_SINGLE_DATASOURCE_PERSISTENCE_READY_COMPONENT);
        } else if (config.targetDatasourceModelName().equals(instance.getName())) {
            pids.removeAll(PIDS.keySet());
        }
        return pids;
    }

    @Override
    public Map<String, Object> getAdditionalProperties(final String pid, final String name, final AsmModel instance, Dictionary<String, Object> properties) {
        checkArgument(PIDS.containsKey(pid), "Unsupported PID: " + pid);
        final Map<String, Object> result = getPidProperties(props, PIDS, pid);
        result.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, name);

        if (RdbmsDaoComponent.class.getName().equals(pid)) {
            result.put("metricsCollector.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dataSource.target", "(" + DAO_DATASOURCE_NAME + "=" + (
                    config.targetDatasourceModelName().trim().isBlank() ?
                            name :
                            config.targetDatasourceModelName().trim())+ ")");

            result.put("instanceCollector.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("selectStatementExecutor.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("modifyStatementExecutor.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("queryFactory.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("optimisticLockEnabled", config.optimisticLockEnabled());
            result.put("type", "rdbms");
        } else if (RdbmsInstanceCollectorComponent.class.getName().equals(pid)) {
            result.put("dataTypeManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dataSource.target", "(" + DAO_DATASOURCE_NAME + "=" + (
                    config.targetDatasourceModelName().trim().isBlank() ?
                            name :
                            config.targetDatasourceModelName().trim())+ ")");
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsParameterMapper.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsResolver.target","(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (RdbmsResolverComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
//            result.put("transformationTraceService.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (SelectStatementExecutorComponent.class.getName().equals(pid)) {
            result.put("dataTypeManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsParameterMapper.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsResolver.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("metricsCollector.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsBuilder.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("queryFactory.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (ModifyStatementExecutorComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsParameterMapper.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsResolver.target","(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("queryFactory.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("metricsCollector.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsBuilder.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (QueryFactoryComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("measureModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("expressionModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            // Only this model's persisted query model (optional reference); the mode comes from this activator's configuration.
            result.put("persistedQueryModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put(QueryFactoryComponent.QUERY_MODEL_MODE, config.queryModelMode());
        } else if (RdbmsBuilderComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsResolver.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("mapperFactory.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsParameterMapper.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("variableResolver.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dialect.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (HU_BLACKBELT_JUDO_SERVICES_PERSISTENCE_COMPONENT_SINGLE_DATASOURCE_PERSISTENCE_READY_COMPONENT.equals(pid)) {
            result.put("persistenceReady.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + (
                    config.targetDatasourceModelName().trim().isBlank() ?
                            name :
                            config.targetDatasourceModelName().trim()) + ")");
        }
        return result;
    }
}
