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

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentConfigurator;
import hu.blackbelt.judo.services.persistence.postgresql.component.PostgresqlDialectComponent;
import hu.blackbelt.judo.services.persistence.postgresql.component.PostgresqlMapperFactoryComponent;
import hu.blackbelt.judo.services.persistence.postgresql.component.PostgresqlRdbmsParameterMapperComponent;
import lombok.extern.slf4j.Slf4j;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.*;

import static com.google.common.base.Preconditions.checkArgument;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        TrackerBasedComponentActivator.SOURCE_TYPE_PROPERTY_KEY + "=hu.blackbelt.judo.meta.asm.runtime.AsmModel"
})

@Slf4j
public class PostgresqlComponentActivator implements TrackerBasedComponentConfigurator<AsmModel> {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Target model dataSource name", type = AttributeType.STRING)
        String targetDatasourceModelName() default "";

    }
    private static final Map<String, Collection<String>> PIDS = ImmutableMap.<String, Collection<String>>builder()
            .put(PostgresqlRdbmsParameterMapperComponent.class.getName(), Collections.emptyList())
            .put(PostgresqlDialectComponent.class.getName(), Collections.emptyList())
            .put(PostgresqlMapperFactoryComponent.class.getName(), Collections.emptyList())
            .build();
    private Map<String, Object> props = new HashMap<>();

    private Config config;

    @Activate
    void start(final Map<String, Object> props, final Config config) {
        this.props = props;
        this.config = config;
    }

    @Override
    public Collection<String> getPIDs(AsmModel instance) {
        final Set<String> pids = new HashSet<>(PIDS.keySet());
        if (config.targetDatasourceModelName().equals(instance.getName())) {
            pids.removeAll(PIDS.keySet());
        }
        return pids;
    }

    @Override
    public Map<String, Object> getAdditionalProperties(final String pid, final String name, final AsmModel instance, Dictionary<String, Object> properties) {
        checkArgument(PIDS.containsKey(pid), "Unsupported PID: " + pid);

        Map<String, Object> result = new HashMap<>();
        result.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, name);

        if (PostgresqlRdbmsParameterMapperComponent.class.getName().equals(pid)) {
            result.put("dataTypeManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("rdbmsModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (PostgresqlDialectComponent.class.getName().equals(pid)) {
            result.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, name);
        } else if (PostgresqlMapperFactoryComponent.class.getName().equals(pid)) {
            result.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, name);
        }
        return result;
    }
}
