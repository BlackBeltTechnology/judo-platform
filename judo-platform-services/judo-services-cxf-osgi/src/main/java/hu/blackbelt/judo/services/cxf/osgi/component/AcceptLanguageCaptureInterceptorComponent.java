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

import hu.blackbelt.judo.runtime.core.jaxrs.cxf.interceptors.AcceptLanguageCaptureInterceptor;
import org.apache.cxf.interceptor.Interceptor;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;

/**
 * OSGi wrapper that registers {@link AcceptLanguageCaptureInterceptor} as a CXF
 * {@link Interceptor} service, one instance per deployed model.
 *
 * <p>Activation is gated by {@link ConfigurationPolicy#REQUIRE}: {@code CxfActivator} creates a
 * factory ConfigAdmin configuration per model with {@code judo.model.name} and
 * {@code interceptor.direction=in} properties. Those props flow through to the registered
 * service so the {@code INTERCEPTORS_IN_FILTER_KEY} LDAP filter published by
 * {@code CxfActivator.addCxfContext(...)} binds this interceptor to the matching model's
 * CXF bus.
 *
 * <p>The interceptor itself has no configurable state, so this component declares no
 * {@code @ObjectClassDefinition} and takes no typed config in {@code @Activate} — SCR still
 * enforces {@code REQUIRE} via the presence of the factory config.
 */
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
public class AcceptLanguageCaptureInterceptorComponent {

    ServiceRegistration serviceRegistration = null;

    @Activate
    public void activate(ComponentContext componentContext) {
        AcceptLanguageCaptureInterceptor interceptor = new AcceptLanguageCaptureInterceptor();
        serviceRegistration = componentContext.getBundleContext().registerService(
                Interceptor.class,
                interceptor,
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
