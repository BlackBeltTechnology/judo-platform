package hu.blackbelt.judo.services.accessmanager.osgi.component;

/*-
 * #%L
 * JUDO Services Access Manager (for OSGi runtime)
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
import hu.blackbelt.judo.runtime.core.accessmanager.DefaultAccessManager;
import hu.blackbelt.judo.runtime.core.accessmanager.api.AccessManager;
import hu.blackbelt.judo.runtime.core.accessmanager.api.AuthenticationInterceptorProvider;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import java.util.Hashtable;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class DefaultAccessManagerComponent {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @NonNull
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AuthenticationInterceptorProvider authenticationInterceptorProvider;

    ServiceRegistration serviceRegistration = null;

    @Activate
    public void activate(ComponentContext componentContext) {
        DefaultAccessManager defaultAccessManager = DefaultAccessManager.builder()
                .asmModel(asmModel)
                .authenticationInterceptorProvider(authenticationInterceptorProvider)
                .build();

        serviceRegistration = componentContext.getBundleContext().registerService(
                AccessManager.class,
                defaultAccessManager,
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
