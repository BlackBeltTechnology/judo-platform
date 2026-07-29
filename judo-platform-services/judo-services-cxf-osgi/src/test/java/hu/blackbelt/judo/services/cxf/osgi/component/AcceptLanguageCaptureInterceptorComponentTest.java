package hu.blackbelt.judo.services.cxf.osgi.component;

/*-
 * #%L
 * JUDO Services CXF (for OSGi runtime)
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;

import java.util.Dictionary;
import java.util.Hashtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies the OSGi wiring of {@link AcceptLanguageCaptureInterceptor}. The interceptor's
 * message-handling behaviour is covered by {@code AcceptLanguageCaptureInterceptorTest} in
 * {@code judo-runtime-core-jaxrs-cxf}; these tests only pin the activate/deactivate contract of
 * the platform's OSGi component.
 */
@ExtendWith(MockitoExtension.class)
class AcceptLanguageCaptureInterceptorComponentTest {

    @Mock
    private ComponentContext componentContext;

    @Mock
    private BundleContext bundleContext;

    @Mock
    private ServiceRegistration<Interceptor> serviceRegistration;

    private AcceptLanguageCaptureInterceptorComponent component;
    private Dictionary<String, Object> componentProps;

    @BeforeEach
    void setUp() {
        component = new AcceptLanguageCaptureInterceptorComponent();
        componentProps = new Hashtable<>();
        componentProps.put("judo.model.name", "TestModel");
        componentProps.put("interceptor.direction", "in");
    }

    @Test
    void activate_registersAcceptLanguageCaptureInterceptorAsCxfInterceptor() {
        when(componentContext.getBundleContext()).thenReturn(bundleContext);
        when(componentContext.getProperties()).thenReturn(componentProps);
        when(bundleContext.registerService(eq(Interceptor.class), any(AcceptLanguageCaptureInterceptor.class),
                any())).thenReturn((ServiceRegistration) serviceRegistration);

        component.activate(componentContext);

        ArgumentCaptor<AcceptLanguageCaptureInterceptor> interceptorCaptor =
                ArgumentCaptor.forClass(AcceptLanguageCaptureInterceptor.class);
        ArgumentCaptor<Dictionary> propsCaptor = ArgumentCaptor.forClass(Dictionary.class);
        verify(bundleContext, times(1)).registerService(eq(Interceptor.class),
                interceptorCaptor.capture(), propsCaptor.capture());

        assertNotNull(interceptorCaptor.getValue(), "interceptor instance must be registered");
        // Props from ComponentContext (judo.model.name / interceptor.direction) must flow through
        // so CxfActivator's INTERCEPTORS_IN_FILTER_KEY LDAP filter can bind this service to the
        // right model bus.
        assertEquals("TestModel", propsCaptor.getValue().get("judo.model.name"));
        assertEquals("in", propsCaptor.getValue().get("interceptor.direction"));
    }

    @Test
    void deactivate_unregistersService_whenPreviouslyRegistered() {
        when(componentContext.getBundleContext()).thenReturn(bundleContext);
        when(componentContext.getProperties()).thenReturn(componentProps);
        when(bundleContext.registerService(eq(Interceptor.class), any(AcceptLanguageCaptureInterceptor.class),
                any())).thenReturn((ServiceRegistration) serviceRegistration);
        component.activate(componentContext);

        component.deactivate();

        verify(serviceRegistration, times(1)).unregister();
    }

    @Test
    void deactivate_isNoop_whenActivateNeverCalled() {
        component.deactivate();

        verify(serviceRegistration, never()).unregister();
    }
}
