package hu.blackbelt.judo.services.security.cxf.osgi.component;

/*-
 * #%L
 * JUDO Services Security for CXF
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
import hu.blackbelt.judo.runtime.core.jaxrs.cxf.interceptors.JudoAuthorizingInterceptor;
import org.apache.cxf.interceptor.Interceptor;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE, immediate = true)
public class JudoAuthorizingInterceptorComponent {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    ServiceRegistration serviceRegistration = null;

    @Activate
    public void activate(ComponentContext componentContext) {
        JudoAuthorizingInterceptor judoAuthorizingInterceptor = JudoAuthorizingInterceptor.builder()
                .asmModel(asmModel)
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                Interceptor.class,
                judoAuthorizingInterceptor,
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
