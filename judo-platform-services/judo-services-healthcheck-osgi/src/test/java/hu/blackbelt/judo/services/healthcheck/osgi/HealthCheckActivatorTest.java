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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceEvent;
import org.osgi.framework.ServiceListener;
import org.osgi.framework.ServiceReference;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.event.Event;

import java.io.IOException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** The health checks of a model are created once, whatever comes first: the event, the model or the activator. */
class HealthCheckActivatorTest {

    private static final int CHECKS_OF_A_MODEL = 6;

    private final List<Configuration> configurations = new ArrayList<>();
    private final List<ServiceListener> listeners = new ArrayList<>();
    private final BundleContext context = mock(BundleContext.class);
    private final HealthCheckActivator.Config config = mock(HealthCheckActivator.Config.class);
    private final HealthCheckActivator activator = new HealthCheckActivator();

    @BeforeEach
    void framework() throws Exception {
        when(config.targetDatasourceModelName()).thenReturn("");
        when(config.securityProvider()).thenReturn("keycloak");
        when(config.bannerFonts()).thenReturn("");
        when(config.bannerHslStart()).thenReturn("");
        when(config.bannerHslEnd()).thenReturn("");
        doAnswer(call -> listeners.add(call.getArgument(0))).when(context).addServiceListener(any(), any());

        activator.configAdmin = mock(ConfigurationAdmin.class);
        when(activator.configAdmin.createFactoryConfiguration(anyString(), any())).thenAnswer(call -> {
            final Configuration configuration = mock(Configuration.class);
            doAnswer(update -> configurations.add(configuration)).when(configuration).update(any());
            doAnswer(delete -> configurations.remove(configuration)).when(configuration).delete();
            return configuration;
        });
        when(activator.configAdmin.listConfigurations(anyString())).thenAnswer(call -> configurations.isEmpty() ? null : configurations.toArray(new Configuration[0]));
    }

    private ServiceReference<?> model() {
        final ServiceReference<?> reference = mock(ServiceReference.class);
        when(reference.getProperty("name")).thenReturn("northwind");
        return reference;
    }

    private void event(final String type) {
        activator.handleEvent(new Event(HealthCheckActivator.MODEL_CHANGED_EVENT, Map.of("modelName", "northwind", "eventType", type)));
    }

    private ServiceReference<?> modelAppears() {
        final ServiceReference<?> reference = model();
        listeners.forEach(l -> l.serviceChanged(new ServiceEvent(ServiceEvent.REGISTERED, reference)));
        return reference;
    }

    private void modelDisappears(final ServiceReference<?> reference) {
        listeners.forEach(l -> l.serviceChanged(new ServiceEvent(ServiceEvent.UNREGISTERING, reference)));
    }

    @Test
    void eventAndThenTheModel() throws Exception {
        activator.start(context, config);
        event("DEPLOY");
        assertEquals(CHECKS_OF_A_MODEL, configurations.size());
        modelAppears();
        assertEquals(CHECKS_OF_A_MODEL, configurations.size());
    }

    @Test
    void activatorStartsAfterTheEventAndTheModel() throws Exception {
        final ServiceReference<?>[] references = {model()};
        doReturn(references).when(context).getAllServiceReferences(any(), anyString());
        activator.start(context, config);
        assertEquals(CHECKS_OF_A_MODEL, configurations.size());
    }

    @Test
    void activatorStartsBetweenTheEventAndTheModel() throws Exception {
        activator.start(context, config);
        assertEquals(0, configurations.size());
        modelAppears();
        assertEquals(CHECKS_OF_A_MODEL, configurations.size());
    }

    @Test
    void modelCanBeDeployedAgain() throws Exception {
        activator.start(context, config);
        event("DEPLOY");
        event("UNDEPLOY");
        assertEquals(0, configurations.size());
        event("DEPLOY");
        assertEquals(CHECKS_OF_A_MODEL, configurations.size());
    }

    @Test
    void stopRemovesTheChecks() throws Exception {
        activator.start(context, config);
        event("DEPLOY");
        activator.stop();
        assertEquals(0, configurations.size());
    }

    @Test
    void undeployEventBeforeTheModelIsGone() throws Exception {
        activator.start(context, config);
        final ServiceReference<?> model = modelAppears();
        event("UNDEPLOY");
        modelDisappears(model);
        assertEquals(0, configurations.size());
    }

    @Test
    void lateUndeployEventKeepsTheChecksOfTheNewModel() throws Exception {
        activator.start(context, config);
        final ServiceReference<?> old = modelAppears();
        modelDisappears(old);
        event("DEPLOY");
        modelAppears();
        event("UNDEPLOY");
        assertEquals(CHECKS_OF_A_MODEL, configurations.size());
    }

    @Test
    void checksStayUntilTheLastServiceOfTheModelIsGone() throws Exception {
        activator.start(context, config);
        final ServiceReference<?> first = modelAppears();
        final ServiceReference<?> second = modelAppears();
        modelDisappears(first);
        assertEquals(CHECKS_OF_A_MODEL, configurations.size());
        modelDisappears(second);
        assertEquals(0, configurations.size());
    }

    @Test
    void eventAfterStopCreatesNothing() throws Exception {
        activator.start(context, config);
        activator.stop();
        event("DEPLOY");
        assertEquals(0, configurations.size());
    }

    @Test
    void failedChecksAreTriedAgain() throws Exception {
        activator.start(context, config);
        final ConfigurationAdmin working = activator.configAdmin;
        activator.configAdmin = mock(ConfigurationAdmin.class);
        when(activator.configAdmin.createFactoryConfiguration(anyString(), any())).thenThrow(new IOException("disk full"));
        event("DEPLOY");
        assertEquals(0, configurations.size());
        activator.configAdmin = working;
        modelAppears();
        assertEquals(CHECKS_OF_A_MODEL, configurations.size());
    }
}
