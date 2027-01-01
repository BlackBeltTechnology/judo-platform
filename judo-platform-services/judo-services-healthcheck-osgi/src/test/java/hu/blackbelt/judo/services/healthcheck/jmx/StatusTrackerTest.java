package hu.blackbelt.judo.services.healthcheck.jmx;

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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.osgi.framework.ServiceReference;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventConstants;

import javax.management.ObjectName;
import java.lang.management.ManagementFactory;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The status of a model follows its own JudoApplicationReady service only (JNG-6580). */
class StatusTrackerTest {

    private final StatusTracker a = tracker("a");
    private final StatusTracker b = tracker("b");

    private static StatusTracker tracker(final String model) {
        final StatusTracker.Config config = mock(StatusTracker.Config.class);
        when(config.modelName()).thenReturn(model);
        final StatusTracker tracker = new StatusTracker();
        tracker.start(config);
        return tracker;
    }

    private void event(final String type, final String model) {
        final ServiceReference<?> reference = mock(ServiceReference.class);
        when(reference.getProperty("modelName")).thenReturn(model);
        final Event event = new Event("org/osgi/framework/ServiceEvent/" + type, Map.of(
                EventConstants.SERVICE, reference,
                EventConstants.SERVICE_OBJECTCLASS, new String[]{JudoApplicationReady.class.getName()}));
        a.handleEvent(event);
        b.handleEvent(event);
    }

    private static Object started(final String model) throws Exception {
        return ManagementFactory.getPlatformMBeanServer().getAttribute(new ObjectName("hu.blackbelt.judo:type=" + model + ",name=Application"), "Started");
    }

    @AfterEach
    void stop() {
        a.stop();
        b.stop();
    }

    @Test
    void eachModelHasItsOwnStatus() throws Exception {
        event("REGISTERED", "a");
        assertEquals(true, started("a"));
        assertEquals(false, started("b"));
        event("REGISTERED", "b");
        event("UNREGISTERING", "a");
        assertEquals(false, started("a"));
        assertEquals(true, started("b"));
    }
}
