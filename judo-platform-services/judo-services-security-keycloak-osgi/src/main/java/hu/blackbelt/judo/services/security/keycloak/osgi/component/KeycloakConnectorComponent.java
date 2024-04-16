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

import com.fasterxml.jackson.databind.ObjectMapper;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.runtime.core.security.OpenIdConfigurationProvider;
import hu.blackbelt.judo.runtime.core.security.keycloak.KeycloakConnector;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = KeycloakConnectorComponent.Config.class)
public class KeycloakConnectorComponent {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Keycloak server URL")
        String serverUrl();

        @AttributeDefinition(name = "Keycloak public URL")
        String publicUrl();

        @AttributeDefinition(name = "Keycloak admin user")
        String adminUser();

        @AttributeDefinition(name = "Keycloak admin password", type = AttributeType.PASSWORD)
        String adminPassword();

        @AttributeDefinition(required = false, name = "Keycloak client secret for admin API", type = AttributeType.PASSWORD)
        String clientSecret();
    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY, target = "(&(source=judo-services-jackson-objectmapper)(type=extended))")
    ObjectMapper objectMapper;

    ServiceRegistration serviceRegistration = null;

    @Activate
    public void activate(ComponentContext componentContext, Config config) {
        KeycloakConnector keycloakConnector = KeycloakConnector.builder()
                .serverUrl(config.serverUrl())
                .externalUrl(config.publicUrl())
                .adminUser(config.adminUser())
                .adminPassword(config.adminPassword())
                .clientSecret(config.clientSecret())
                .asmModel(asmModel)
                .objectMapper(objectMapper)
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                new String[] {KeycloakConnector.class.getName(), OpenIdConfigurationProvider.class.getName()},
                keycloakConnector,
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
