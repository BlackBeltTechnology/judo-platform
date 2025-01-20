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
import hu.blackbelt.judo.dao.api.PayloadValidator;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.validator.DefaultPayloadValidator;
import hu.blackbelt.judo.runtime.core.validator.ValidatorProvider;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = DefaultPayloadValidatorComponent.Config.class)
public class DefaultPayloadValidatorComponent<ID> {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Required string validator option", description = "Option to configure how required string attribute is validated (ACCEPT_EMPTY, ACCEPT_NON_EMPTY).")
        String requiredStringValidatorOption() default "ACCEPT_NON_EMPTY";
    }

    ServiceRegistration<PayloadValidator> serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    ValidatorProvider validatorProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataTypeManager dataTypeManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierProvider<ID> identifierProvider;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        DefaultPayloadValidator defaultPayloadValidator = DefaultPayloadValidator.builder()
                .validatorProvider(validatorProvider)
                .asmModel(asmModel)
                .identifierProvider(identifierProvider)
                .coercer(dataTypeManager.getCoercer())
                .requiredStringValidatorOption(DefaultPayloadValidator.RequiredStringValidatorOption.valueOf(config.requiredStringValidatorOption()))
                .build();

        serviceRegistration = componentContext.getBundleContext().registerService(
                PayloadValidator.class,
                defaultPayloadValidator,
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
