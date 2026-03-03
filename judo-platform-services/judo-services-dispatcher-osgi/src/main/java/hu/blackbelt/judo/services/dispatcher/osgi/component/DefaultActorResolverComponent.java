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
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.accessmanager.api.AuthenticationInterceptorProvider;
import hu.blackbelt.judo.runtime.core.dispatcher.DefaultActorResolver;
import hu.blackbelt.judo.runtime.core.dispatcher.security.ActorResolver;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.Hashtable;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = DefaultActorResolverComponent.Config.class)
public class DefaultActorResolverComponent {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Check/load mapped actors (by default, without needed principal/actor instance for operation)")
        boolean checkMappedActors() default true;

        @AttributeDefinition(name = "Acceptable clients mapping (format: ActorFQN=client1,client2;OtherActor=client3). Client values must use dots, not dashes.")
        String acceptableClients() default "";
    }

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DAO dao;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataTypeManager dataTypeManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AuthenticationInterceptorProvider authenticationInterceptorProvider;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        DefaultActorResolver defaultActorResolver = DefaultActorResolver.builder()
                .asmModel(asmModel)
                .dao(dao)
                .dataTypeManager(dataTypeManager)
                .authenticationInterceptorProvider(authenticationInterceptorProvider)
                .checkMappedActors(config.checkMappedActors())
                .acceptableClients(config.acceptableClients())
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                ActorResolver.class,
                defaultActorResolver,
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
