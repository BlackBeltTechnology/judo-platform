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

import hu.blackbelt.judo.dao.api.DAO;
import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.dispatcher.api.Context;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.runtime.core.validator.*;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.Collection;
import java.util.concurrent.CopyOnWriteArraySet;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = DefaultValidatorRegistrationComponent.Config.class)
public class DefaultValidatorRegistrationComponent<ID> {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Enable min length validation", description = "Enable minimum length validation provided by JUDO platform", type = AttributeType.BOOLEAN)
        boolean enableMinLengthValidation() default true;

        @AttributeDefinition(name = "Enable max length validation", description = "Enable maximum length validation provided by JUDO platform", type = AttributeType.BOOLEAN)
        boolean enableMaxLengthValidation() default true;

        @AttributeDefinition(name = "Enable pattern validation", description = "Enable pattern validation provided by JUDO platform", type = AttributeType.BOOLEAN)
        boolean enablePatternValidation() default true;

        @AttributeDefinition(name = "Enable precision validation", description = "Enable precision validation provided by JUDO platform", type = AttributeType.BOOLEAN)
        boolean enablePrecisionValidation() default true;

        @AttributeDefinition(name = "Enable range validation", description = "Enable range validation provided by JUDO platform", type = AttributeType.BOOLEAN)
        boolean enableRangeValidation() default true;

        @AttributeDefinition(name = "Enable identifier attribute unique value validation", description = "Enable identifier attribute unique value validation provided by JUDO platform", type = AttributeType.BOOLEAN)
        boolean enableAttributeUniqueValidation() default true;

    }

    @Reference
    DAO<ID> dao;

    @Reference
    AsmModel asmModel;

    @Reference
    IdentifierProvider<ID> identifierProvider;

    @Reference
    Context context;

    Collection<ServiceRegistration<Validator>> serviceRegistrations = new CopyOnWriteArraySet();

    ComponentContext componentContext;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        this.componentContext = componentContext;
        if (config.enableMinLengthValidation()) {
            addValidator(new MinLengthValidator());
        }
        if (config.enableMaxLengthValidation()) {
            addValidator(new MaxLengthValidator());
        }
        if (config.enablePatternValidation()) {
            addValidator(new PatternValidator());
        }
        if (config.enablePrecisionValidation()) {
            addValidator(new PrecisionValidator());
        }
        if (config.enableRangeValidation()) {
            addValidator( new RangeValidator<ID>(dao, identifierProvider, context, asmModel));
        }
        if (config.enableAttributeUniqueValidation()) {
            addValidator( new UniqueAttributeValidator<>(dao, asmModel, identifierProvider, context));
        }
    }

    @Deactivate
    public void deactivate() {
        serviceRegistrations.forEach(s -> {
            try {
                s.unregister();
            } catch (Exception e) {
            }
        });
    }

    private void addValidator(Validator validator) {
        ServiceRegistration serviceRegistration = componentContext.getBundleContext().registerService(
                Validator.class,
                validator,
                componentContext.getProperties());
        serviceRegistrations.add(serviceRegistration);
    }

}
