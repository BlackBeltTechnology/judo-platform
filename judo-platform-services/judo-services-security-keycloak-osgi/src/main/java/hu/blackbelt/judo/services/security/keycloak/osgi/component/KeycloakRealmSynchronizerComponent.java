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

import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.runtime.core.security.keycloak.KeycloakAdminClient;
import hu.blackbelt.judo.runtime.core.security.keycloak.KeycloakRealmSynchronizer;
import hu.blackbelt.judo.services.security.osgi.IdentityManagerReady;
import hu.blackbelt.judo.tatami.core.TransformationTrace;
import hu.blackbelt.judo.tatami.core.TransformationTraceService;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.stream.Collectors;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
public class KeycloakRealmSynchronizerComponent {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Support login by email", type = AttributeType.BOOLEAN)
        boolean realm_loginByEmail() default true;

        @AttributeDefinition(name = "Default access type for humans")
        String client_accessType_human() default "CONFIDENTIAL";

        @AttributeDefinition(name = "Default access type for systems")
        String client_accessType_system() default "BEARER_ONLY";

        @AttributeDefinition(name = "CORS allow origin", description = "Comma-separated list of Access-Control-Allow-Origin")
        String cors_allowOrigin();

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
    KeycloakAdminClient keycloakAdminClient;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    KeycloakModel keycloakModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    TransformationTraceService transformationTraceService;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    TransformationTrace transformationTrace;

    ServiceRegistration serviceRegistration = null;

    ServiceRegistration<IdentityManagerReady> identityManagerReadyRegistration = null;


    @Activate
    public void activate(ComponentContext componentContext, Config config) {
        Collection<String> corsAllowOrigin;
        if (config.cors_allowOrigin() != null) {
            corsAllowOrigin = Arrays.stream(config.cors_allowOrigin().split(",")).map(v -> v.trim()).collect(Collectors.toList());
        } else {
            corsAllowOrigin = Collections.emptySet();
        }
        KeycloakRealmSynchronizer.AccessType systemDefaultAccessType = KeycloakRealmSynchronizer.AccessType.valueOf(config.client_accessType_system());
        KeycloakRealmSynchronizer.AccessType humanDefaultSystemAccessType = KeycloakRealmSynchronizer.AccessType.valueOf(config.client_accessType_human());

        KeycloakRealmSynchronizer keycloakRealmSynchronizer = KeycloakRealmSynchronizer.builder()
                .asyncServiceCall(config.asyncServiceCall())
                .corsAllowOrigin(corsAllowOrigin)
                .systemDefaultAccessType(systemDefaultAccessType)
                .humanDefaultSystemAccessType(humanDefaultSystemAccessType)
                .supportLoginByEmail(config.realm_loginByEmail())
                .retryMaxAttempts(config.retryMaxAttempts())
                .retryExponentialBackoff(config.retryExponentialBackoff())
                .retryWaitDuration(config.retryWaitDuration())
                .keycloakModel(keycloakModel)
                .keycloakAdminClient(keycloakAdminClient)
                .transformationTrace(transformationTrace)
                .transformationTraceService(transformationTraceService)
                .registerIdentityManagerReady(() -> {
                    identityManagerReadyRegistration = componentContext.getBundleContext()
                            .registerService(IdentityManagerReady.class,
                                    new IdentityManagerReady(){},
                                    componentContext.getProperties());
                })
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                KeycloakRealmSynchronizer.class,
                keycloakRealmSynchronizer,
                componentContext.getProperties());

        keycloakRealmSynchronizer.synchronizeAllRealms();
    }

    @Deactivate
    public void deactivate() {
        if (identityManagerReadyRegistration != null) {
            try {
                identityManagerReadyRegistration.unregister();
            } catch (Exception e) {
            }
        }
        if (serviceRegistration != null) {
            try {
                serviceRegistration.unregister();
            } catch (Exception e) {
            }
        }
    }
}
