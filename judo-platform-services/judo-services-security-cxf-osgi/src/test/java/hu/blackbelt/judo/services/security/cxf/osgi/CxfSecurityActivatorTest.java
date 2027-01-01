package hu.blackbelt.judo.services.security.cxf.osgi;

/*-
 * #%L
 * JUDO Services Security for CXF (for OSGi runtime)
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

import org.apache.cxf.rs.security.cors.CrossOriginResourceSharingFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

import java.util.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Each model has its own CORS filter (JNG-6579). */
class CxfSecurityActivatorTest {

    private final Map<String, ServiceRegistration<?>> filters = new HashMap<>();
    private final CxfSecurityActivator activator = new CxfSecurityActivator();

    @BeforeEach
    void twoModels() {
        final BundleContext context = mock(BundleContext.class);
        when(context.registerService(eq(CrossOriginResourceSharingFilter.class), any(CrossOriginResourceSharingFilter.class), any())).thenAnswer(call -> {
            final ServiceRegistration<?> registration = mock(ServiceRegistration.class);
            filters.put((String) ((Dictionary<?, ?>) call.getArgument(2)).get("judo.model.name"), registration);
            return registration;
        });
        activator.start(context, Map.of(), null);
        activator.registerCustomServices("a", null);
        activator.registerCustomServices("b", null);
    }

    @Test
    void removingAModelKeepsTheFilterOfTheOther() {
        activator.unregisterCustomServices("a");
        verify(filters.get("a")).unregister();
        verify(filters.get("b"), never()).unregister();
    }

    @Test
    void stopRemovesAllFilters() {
        activator.stop();
        verify(filters.get("a")).unregister();
        verify(filters.get("b")).unregister();
    }
}
