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

import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.dispatcher.DefaultIdentifierSigner;
import hu.blackbelt.judo.runtime.core.dispatcher.security.IdentifierSigner;
import org.jose4j.jws.AlgorithmIdentifiers;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.Hashtable;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = DefaultIdentifierSignerComponent.Config.class)
public class DefaultIdentifierSignerComponent {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "JWT signature algorithm")
        String algorithm() default AlgorithmIdentifiers.HMAC_SHA512;

        @AttributeDefinition(required = false, name = "BASE64 coded secret for HMAC key")
        String secret();

        @AttributeDefinition(required = false, name = "BASE64 coded JSON of private and public RSA/EC key pair")
        String keys();
    }

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataTypeManager dataTypeManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierProvider identifierProvider;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        IdentifierSigner defaultIdentifierSigner = DefaultIdentifierSigner.builder()
                .asmModel(asmModel)
                .dataTypeManager(dataTypeManager)
                .identifierProvider(identifierProvider)

                .algorithm(config.algorithm())
                .keys(config.keys())
                .secret(config.secret())

                .build();

        serviceRegistration = componentContext.getBundleContext().registerService(
                IdentifierSigner.class,
                defaultIdentifierSigner,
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
