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

import hu.blackbelt.judo.services.healthcheck.JudoApplicationReady;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** JudoApplicationReady is there exactly while all monitored services are there (JNG-6580). */
class ApplicationListenerTest {

    private final Collection<ServiceRegistration<?>> ready = new ConcurrentLinkedQueue<>();
    private final ApplicationListener listener = new ApplicationListener();
    private ApplicationListener.ApplicationServiceTracker tracker;
    private List<ServiceReference<?>> services;

    @BeforeEach
    void listener() {
        listener.modelName = "northwind";
        final BundleContext context = mock(BundleContext.class);
        when(context.registerService(eq(JudoApplicationReady.class), any(JudoApplicationReady.class), any())).thenAnswer(call -> {
            final ServiceRegistration<?> registration = mock(ServiceRegistration.class);
            doAnswer(unregister -> ready.remove(registration)).when(registration).unregister();
            ready.add(registration);
            return registration;
        });
        tracker = listener.new ApplicationServiceTracker(context, mock(org.osgi.framework.Filter.class));
        services = listener.classesToMonitor.stream().map(ApplicationListenerTest::service).collect(Collectors.toList());
    }

    private static ServiceReference<?> service(final String className) {
        final ServiceReference<?> reference = mock(ServiceReference.class);
        when(reference.getPropertyKeys()).thenReturn(new String[]{Constants.OBJECTCLASS});
        when(reference.getProperty(Constants.OBJECTCLASS)).thenReturn(new String[]{className});
        return reference;
    }

    @Test
    void readyOnlyWhileAllServicesAreThere() {
        services.subList(1, services.size()).forEach(tracker::addingService);
        assertEquals(0, ready.size());
        tracker.addingService(services.get(0));
        assertEquals(1, ready.size());
        tracker.removedService(services.get(0), null);
        assertEquals(0, ready.size());
        tracker.addingService(services.get(0));
        assertEquals(1, ready.size());
    }

    @RepeatedTest(200)
    void readyOnceWhenServicesArriveAtTheSameTime() throws Exception {
        final ExecutorService pool = Executors.newFixedThreadPool(services.size());
        try {
            final CyclicBarrier start = new CyclicBarrier(services.size());
            final List<Callable<Object>> arrivals = services.stream().map(s -> (Callable<Object>) () -> {
                start.await();
                return tracker.addingService(s);
            }).collect(Collectors.toList());
            for (final Future<Object> f : pool.invokeAll(arrivals)) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, ready.size());
    }

    @Test
    void stopWithdrawsTheReadyState() {
        listener.serviceTracker = tracker;
        services.forEach(tracker::addingService);
        listener.stop();
        assertEquals(0, ready.size());
    }

    @Test
    void serviceThatArrivesWhileStoppingReportsNothing() {
        listener.serviceTracker = tracker;
        services.subList(1, services.size()).forEach(tracker::addingService);
        listener.stop();
        tracker.addingService(services.get(0));
        assertEquals(0, ready.size());
    }
}
