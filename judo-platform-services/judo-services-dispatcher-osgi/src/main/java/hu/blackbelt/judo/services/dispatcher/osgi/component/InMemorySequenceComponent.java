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

import hu.blackbelt.judo.dispatcher.api.Sequence;
import hu.blackbelt.judo.runtime.core.dispatcher.sequence.InMemorySequence;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.Hashtable;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        Sequence.TYPE_KEY + "=" + InMemorySequenceComponent.TYPE
})
@Designate(ocd = InMemorySequenceComponent.Config.class)
@NoArgsConstructor
@AllArgsConstructor
public class InMemorySequenceComponent {

    static final String TYPE = "transient";

    @ObjectClassDefinition()
    public @interface Config {

        @AttributeDefinition(name = "start", description = "Start value", type = AttributeType.LONG)
        long start() default 1L;

        @AttributeDefinition(name = "increment", description = "Increment by", type = AttributeType.LONG)
        long increment() default 1L;
    }

    ServiceRegistration serviceRegistration = null;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        InMemorySequence inMemorySequence = new InMemorySequence(config.start(), config.increment());
        serviceRegistration = componentContext.getBundleContext().registerService(
                Sequence.class,
                inMemorySequence,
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
