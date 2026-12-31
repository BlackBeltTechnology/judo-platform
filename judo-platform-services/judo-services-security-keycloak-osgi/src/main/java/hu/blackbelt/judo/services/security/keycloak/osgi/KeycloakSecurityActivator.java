package hu.blackbelt.judo.services.security.keycloak.osgi;

/*-
 * #%L
 * JUDO Services Keycloak Security (for OSGi runtime)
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
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentConfigurator;
import hu.blackbelt.judo.services.security.keycloak.osgi.component.*;
import lombok.extern.slf4j.Slf4j;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.*;

import static com.google.common.base.Preconditions.checkArgument;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        TrackerBasedComponentActivator.SOURCE_TYPE_PROPERTY_KEY + "=hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel"
})
@Designate(ocd = KeycloakSecurityActivator.Config.class)
@Slf4j
public class KeycloakSecurityActivator implements TrackerBasedComponentConfigurator<KeycloakModel> {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Target model dataSource name", type = AttributeType.STRING)
        String targetDatasourceModelName() default "";

        @AttributeDefinition
        boolean managementEnabled() default false;

        @AttributeDefinition
        String allowOrigin();

        @AttributeDefinition(name = "Asynchronous call of server with fault tolerance ")
        boolean asyncServiceCall() default true;

        @AttributeDefinition(name = "Maximum number of attempts.")
        int retryMaxAttempts() default 1000;

        @AttributeDefinition(name = "Use exponential backoff")
        boolean retryExponentialBackoff() default true;

        @AttributeDefinition(name = "Duration wait milliseconds between retry attempts. With the exponential backoff the inital wait duration")
        long retryWaitDuration() default 1000L;

    }

    public static final String MODEL_NAME = "modelName";
    public static final String TRACE_NAME = "traceName";
    private static final String NO_PASSWORD_POLICY_NAME = "NO_PASSWORD";
    private static final String SAME_EMAIL_POLICY_NAME = "SAME_EMAIL";
    private static final String SAME_USERNAME_POLICY_NAME = "SAME_USERNAME";
    private static final String PASSWORD_POLICY_ID_KEY = "policy";
    static final String ENABLE_USER_MANAGER = "enableUserManager";

    private static final Map<String, Collection<String>> PIDS = ImmutableMap.<String, Collection<String>>builder()
            .put(KeycloakConnectorComponent.class.getName(), Arrays.asList("serverUrl", "publicUrl", "adminUser", "adminPassword", "clientSecret"))
            .put(KeycloakRealmSynchronizerComponent.class.getName(), Collections.emptySet())
            .put(KeycloakAdminClientComponent.class.getName(), Collections.emptySet())
            .put(KeycloakUserManagerComponent.class.getName(), Arrays.asList("updateExistingUsers", "requiredActions"))
            .put(NoPasswordPolicyComponent.class.getName(), Collections.emptySet())
            .put(SameEmailPasswordPolicyComponent.class.getName(), Collections.emptySet())
            .put(SameUsernamePasswordPolicyComponent.class.getName(), Collections.emptySet())
            .build();

    private Map<String, Object> props = new HashMap<>();

    private boolean managementEnabled;
    private String allowOrigin;

    private Config config;

    @Activate
    void start(final Map<String, Object> props, final Config config) {
        this.config = config;
        managementEnabled = config.managementEnabled();
        allowOrigin = config.allowOrigin();
        this.props = props;
        log.info("Using Keycloak server: {} - Public: {}", props.get("serverUrl"), props.get("publicUrl"));
    }

    @Override
    public Collection<String> getPIDs(KeycloakModel instance) {
        final Collection<String> pids =  managementEnabled
                ? PIDS.keySet()
                : Arrays.asList(KeycloakConnectorComponent.class.getName());

        if (config.targetDatasourceModelName().equals(instance.getName())) {
            pids.removeAll(PIDS.keySet());
        }
        return pids;
    }

    @Override
    public Map<String, Object> getAdditionalProperties(final String pid, final String name, final KeycloakModel instance, Dictionary<String, Object> properties) {
        checkArgument(PIDS.containsKey(pid), "Unsupported PID: " + pid);
        final Map<String, Object> result = getPidProperties(props, PIDS, pid);
        if (KeycloakConnectorComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (KeycloakRealmSynchronizerComponent.class.getName().equals(pid)) {
            result.put("keycloakModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("keycloakConnector.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("transformationTrace.target", "(&(" + MODEL_NAME + "=" + name + ")(" + TRACE_NAME + "=asm2keycloak))");

            result.put("realm.loginByEmail", props.get("loginByEmail"));
            result.put("client.accessType.human", props.get("humanAccessType"));
            result.put("client.accessType.system", props.get("systemAccessType"));
            result.put("cors.allowOrigin", allowOrigin);
        } else if (KeycloakUserManagerComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("transformationTrace.target", "(&(" + MODEL_NAME + "=" + name + ")(" + TRACE_NAME + "=asm2keycloak))");
            result.put("identityManagerReady.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("keycloakConnector.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("defaultPasswordPolicy.target", "(&(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")(policy=" + props.getOrDefault("defaultPasswordPolicy", NO_PASSWORD_POLICY_NAME) + "))");

            // the name is the one written by KeycloakSecurityActivator.template
            result.put("enabled", props.getOrDefault(ENABLE_USER_MANAGER, true));
        } else if (NoPasswordPolicyComponent.class.getName().equals(pid)) {
            result.put(PASSWORD_POLICY_ID_KEY, NO_PASSWORD_POLICY_NAME);
        } else if (SameEmailPasswordPolicyComponent.class.getName().equals(pid)) {
            result.put(PASSWORD_POLICY_ID_KEY, SAME_EMAIL_POLICY_NAME);
        } else if (SameUsernamePasswordPolicyComponent.class.getName().equals(pid)) {
            result.put(PASSWORD_POLICY_ID_KEY, SAME_USERNAME_POLICY_NAME);
        }
        return result;
    }
}
