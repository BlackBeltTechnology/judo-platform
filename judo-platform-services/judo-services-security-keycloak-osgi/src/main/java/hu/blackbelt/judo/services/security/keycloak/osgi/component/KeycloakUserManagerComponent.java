package hu.blackbelt.judo.services.security.keycloak.osgi.component;

/*-
 * #%L
 * JUDO Services Keycloak Security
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

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.runtime.core.security.PasswordPolicy;
import hu.blackbelt.judo.runtime.core.security.UserManager;
import hu.blackbelt.judo.runtime.core.security.keycloak.KeycloakAdminClient;
import hu.blackbelt.judo.runtime.core.security.keycloak.KeycloakUserManager;
import hu.blackbelt.judo.services.security.osgi.IdentityManagerReady;
import hu.blackbelt.judo.tatami.core.TransformationTrace;
import hu.blackbelt.judo.tatami.core.TransformationTraceService;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = KeycloakUserManagerComponent.Config.class)
public class KeycloakUserManagerComponent {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Enable user manager", type = AttributeType.BOOLEAN)
        boolean enabled() default true;

        @AttributeDefinition(name = "Update existing users on create", type = AttributeType.BOOLEAN)
        boolean updateExistingUsers() default false;

        @AttributeDefinition(name = "Comma-separated list of required actions on create")
        String requiredActions();

        @AttributeDefinition(name = "Asynchronous call of server with fault tolerance ")
        boolean asyncServiceCall() default true;

        @AttributeDefinition(name = "Maximum number of attempts.")
        int retryMaxAttempts() default 1000;

        @AttributeDefinition(name = "Use exponential backoff")
        boolean retryExponentialBackoff() default true;

        @AttributeDefinition(name = "Duration wait milliseconds between retry attempts. With the exponential backoff the inital wait duration")
        long retryWaitDuration() default 1000L;
    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    PasswordPolicy<String> defaultPasswordPolicy;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    TransformationTraceService transformationTraceService;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    TransformationTrace transformationTrace;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    KeycloakAdminClient keycloakAdminClient;

    private KeycloakUserManager keycloakUserManager;
    ServiceRegistration serviceRegistration = null;
    private volatile IdentityManagerReady identityManagerReady = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY,
            name = "identityManagerReady",
            bind = "bindIdentityManagerReady",
            unbind = "unbindIdentityManagerReady",
            policy = ReferencePolicy.DYNAMIC,
            cardinality = ReferenceCardinality.OPTIONAL)
    void bindIdentityManagerReady(IdentityManagerReady identityManagerReady) {
        this.identityManagerReady = identityManagerReady;
        if (keycloakUserManager != null) {
            keycloakUserManager.setIdentityManagerReady(true);
        }
    };

    void unbindIdentityManagerReady(IdentityManagerReady identityManagerReady) {
        this.identityManagerReady = null;
        if (keycloakUserManager != null) {
            keycloakUserManager.setIdentityManagerReady(false);
        }
    };

    @Activate
    public void activate(ComponentContext componentContext, Config config) {
        keycloakUserManager = KeycloakUserManager.builder()
                .enabled(config.enabled())
                .updateExistingUsers(config.updateExistingUsers())
                .requiredActions(config.requiredActions())
                .asyncServiceCall(config.asyncServiceCall())
                .retryMaxAttempts(config.retryMaxAttempts())
                .retryExponentialBackoff(config.retryExponentialBackoff())
                .retryWaitDuration(config.retryWaitDuration())
                .asmModel(asmModel)
                .defaultPasswordPolicy(defaultPasswordPolicy)
                .transformationTrace(transformationTrace)
                .transformationTraceService(transformationTraceService)
                .keycloakAdminClient(keycloakAdminClient)
                .build();
        keycloakUserManager.setIdentityManagerReady(identityManagerReady != null);
        serviceRegistration = componentContext.getBundleContext().registerService(
                UserManager.class,
                keycloakUserManager,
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
