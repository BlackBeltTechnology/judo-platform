package hu.blackbelt.judo.services.dispatcher.osgi.component;

/*-
 * #%L
 * JUDO Services Dispatcher (for OSGi runtime)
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

import hu.blackbelt.judo.dispatcher.api.Context;
import hu.blackbelt.judo.runtime.core.dispatcher.environment.PrincipalLocaleProvider;
import hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig;
import hu.blackbelt.osgi.i18n.api.LocaleProvider;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * Registers {@link PrincipalLocaleProvider} as a {@link LocaleProvider} OSGi service, so
 * {@code I18nServiceImpl}'s optional {@code @Reference LocaleProvider} binds to it and backend
 * message bundles resolve in the authenticated user's locale.
 *
 * <p>The `principalLocaleAttribute` doubles as the key for both the token-claim lookup
 * (`principal.getAttributes().get(...)`) and the stored-payload lookup — so it MUST be set
 * (typically to `"locale"`) for any principal-based locale resolution to occur. Blank keeps every
 * principal tier OFF (backward compatible default). {@code browserLanguageCheck} is intentionally
 * not exposed here because the provider does not consume it (it lives only on the resolver).
 */
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = PrincipalLocaleProviderComponent.Config.class)
public class PrincipalLocaleProviderComponent {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Name of the principal attribute (OIDC claim / stored actor attribute) that carries the user's BCP-47 locale tag. Blank keeps the principal-locale feature OFF.", required = false)
        String principalLocaleAttribute() default "";

        @AttributeDefinition(name = "Comma-separated list of supported BCP-47 language tags (e.g. en-US,hu-HU). Blank disables the filter.", required = false)
        String supportedLanguages() default "";

        @AttributeDefinition(name = "Default BCP-47 language tag returned when no principal-scoped locale is resolvable.", required = false)
        String defaultLanguage() default "en-US";
    }

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    Context context;

    @Activate
    public void activate(ComponentContext componentContext, Config config) {
        PrincipalLocaleProvider provider = new PrincipalLocaleProvider(
                context,
                PrincipalLocaleConfig.builder()
                        .principalLocaleAttribute(config.principalLocaleAttribute())
                        .supportedLanguages(config.supportedLanguages())
                        .defaultLanguage(config.defaultLanguage())
                        .build());
        serviceRegistration = componentContext.getBundleContext().registerService(
                LocaleProvider.class,
                provider,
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
