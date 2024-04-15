package hu.blackbelt.judo.services.dao.compose;

/*-
 * #%L
 * JUDO Services Composite Data Access Objects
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
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentConfigurator;
import hu.blackbelt.judo.services.dao.compose.component.UserManagerdWrapperDaoComponent;
import lombok.extern.slf4j.Slf4j;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import javax.sql.DataSource;
import java.util.*;

import static com.google.common.base.Preconditions.checkArgument;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        TrackerBasedComponentActivator.SOURCE_TYPE_PROPERTY_KEY + "=javax.sql.DataSource"
})
@Slf4j
public class RdbmsCompositeDaoActivator implements TrackerBasedComponentConfigurator<DataSource> {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Enabled user manager", type = AttributeType.BOOLEAN)
        boolean userManagerEnabled() default true;

    }

    private static final Map<String, Collection<String>> PIDS = ImmutableMap.<String, Collection<String>>builder()
            .put(UserManagerdWrapperDaoComponent.class.getName(), Collections.emptySet())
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
        return "dao.datasource.name";
    }

    @Override
    public Collection<String> getPIDs(DataSource instance) {
        return PIDS.keySet();
    }

    @Override
    public Map<String, Object> getAdditionalProperties(final String pid, final String name, final DataSource instance, Dictionary<String, Object> properties) {
        checkArgument(PIDS.containsKey(pid), "Unsupported PID: " + pid);
        final Map<String, Object> result = getPidProperties(props, PIDS, pid);
        result.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, name);

        if (UserManagerdWrapperDaoComponent.class.getName().equals(pid)) {
            result.put("dao.target", "(&(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")(type=rdbms))");
            result.put("userManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("userManagerEnabled", config.userManagerEnabled());
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("type", "composite");
        }
        return result;
    }
}
