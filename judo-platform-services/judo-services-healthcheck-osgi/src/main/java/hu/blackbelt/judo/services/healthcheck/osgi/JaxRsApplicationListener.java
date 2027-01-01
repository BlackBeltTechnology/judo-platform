package hu.blackbelt.judo.services.healthcheck.osgi;

/*-
 * #%L
 * JUDO Services Healthcheck (for OSGi runtime)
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
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.*;
import org.osgi.service.component.annotations.*;
import org.osgi.util.tracker.ServiceTracker;

import jakarta.ws.rs.core.Application;
import java.util.Collection;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class JaxRsApplicationListener {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    private static final String JUDO_MODEL_NAME_KEY = "judo.model.name";

    private String modelName;
    private final Collection<String> actorTypes = ConcurrentHashMap.newKeySet();

    private final Collection<String> activeActorTypes = ConcurrentHashMap.newKeySet();

    private ServiceRegistration<JaxRsApplicationsReady> jaxRsApplicationsReadyServiceRegistration;

    private JaxRsApplicationTracker tracker;

    @Activate
    @SneakyThrows
    void start(final BundleContext context) {
        modelName = asmModel.getName();
        actorTypes.clear();
        final AsmUtils asmUtils = new AsmUtils(asmModel.getResourceSet());
        actorTypes.addAll(asmUtils.getAllActorTypes().stream()
                .map(a -> AsmUtils.getClassifierFQName(a))
                .collect(Collectors.toSet()));
        activeActorTypes.clear();

        tracker = new JaxRsApplicationTracker(context);
        tracker.open(true);
    }

    @Deactivate
    void stop() {
        if (tracker != null) {
            tracker.close();
            tracker = null;
        }
        if (jaxRsApplicationsReadyServiceRegistration != null) {
            try {
                jaxRsApplicationsReadyServiceRegistration.unregister();
            } catch (IllegalStateException e) {
                if (!e.getMessage().startsWith("Service already unregistered")) {
                    throw e;
                }
            }
            jaxRsApplicationsReadyServiceRegistration = null;
        }
    }

    private class JaxRsApplicationTracker extends ServiceTracker<Application, Application> {

        JaxRsApplicationTracker(final BundleContext context) throws InvalidSyntaxException {
            super(context, context.createFilter("(&(" + Constants.OBJECTCLASS + "=" + Application.class.getName() +
                    ")(" + JUDO_MODEL_NAME_KEY + "=" + modelName + "))"), null);
        }

        @Override
        public Application addingService(final ServiceReference<Application> serviceReference) {
            final Application instance = super.addingService(serviceReference);
            final String applicationName = (String) serviceReference.getProperty("jaxrs.application.name");
            if (applicationName != null) {
                activeActorTypes.add(applicationName);
            }
            if (activeActorTypes.containsAll(actorTypes)) {
                log.info("All JAX-RS applications are enabled");
                final Dictionary<String, Object> props = new Hashtable<>();
                props.put(JUDO_MODEL_NAME_KEY, modelName);
                jaxRsApplicationsReadyServiceRegistration = context.registerService(JaxRsApplicationsReady.class, new JaxRsApplicationsReady() {
                }, props);
            }
            return instance;
        }

        @Override
        public void removedService(final ServiceReference<Application> serviceReference, final Application service) {
            final String applicationName = (String) serviceReference.getProperty("jaxrs.application.name");
            if (applicationName != null) {
                if (jaxRsApplicationsReadyServiceRegistration != null) {
                    try {
                        jaxRsApplicationsReadyServiceRegistration.unregister();
                    } catch (IllegalStateException e) {
                        if (!e.getMessage().startsWith("Service already unregistered")) {
                            throw e;
                        }
                    }
                    jaxRsApplicationsReadyServiceRegistration = null;
                }
                activeActorTypes.remove(applicationName);
                log.info("NOT all JAX-RS applications are enabled");
            }
            super.removedService(serviceReference, service);
        }
    }
}
