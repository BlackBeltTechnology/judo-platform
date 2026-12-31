package hu.blackbelt.judo.services.cxf.osgi.component;

/*-
 * #%L
 * JUDO Services CXF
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

import hu.blackbelt.judo.runtime.core.jaxrs.providers.SetDefaultContentTypePreMatchContainerRequestFilter;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import jakarta.ws.rs.container.ContainerRequestFilter;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = SetDefaultContentTypePreMatchContainerRequestFilterComponent.Config.class)
public class SetDefaultContentTypePreMatchContainerRequestFilterComponent {

    public static final String APPLICTION_JSON = "application/json";

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition
        String defaultRequestContentType() default APPLICTION_JSON;
    }

    ServiceRegistration serviceRegistration = null;

    @Activate
    public void activate(ComponentContext componentContext, SetDefaultContentTypePreMatchContainerRequestFilterComponent.Config config) {
        SetDefaultContentTypePreMatchContainerRequestFilter clientExceptionMapper = SetDefaultContentTypePreMatchContainerRequestFilter.builder()
                .defaultRequestContentType(config.defaultRequestContentType())
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                ContainerRequestFilter.class,
                clientExceptionMapper,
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
