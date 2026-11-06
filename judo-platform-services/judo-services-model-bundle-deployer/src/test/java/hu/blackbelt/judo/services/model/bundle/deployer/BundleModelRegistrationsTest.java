package hu.blackbelt.judo.services.model.bundle.deployer;

/*-
 * #%L
 * JUDO Services Model Bundle Deployer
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
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.tatami.asm2query.PersistedQueryModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Dictionary;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link BundleModelRegistrations}: the {@link PersistedQueryModel} service is registered before the model services and
 * unregistered after them, with the model name (and the file digests) as service properties.
 * See change: persisted-query-model (task 1.2).
 */
class BundleModelRegistrationsTest {

    static ModelBundleFixture withQuery;
    static ModelBundleFixture withoutQuery;

    @BeforeAll
    static void buildBundles() {
        withQuery = ModelBundleFixture.build(false, true);
        withoutQuery = ModelBundleFixture.build(true, false);
    }

    /** A bundle context recording every registration and unregistration in order. */
    private static final class RecordingContext {
        final List<String> events = new ArrayList<>();
        final Map<String, Dictionary<String, ?>> properties = new HashMap<>();
        final BundleContext context = mock(BundleContext.class);

        @SuppressWarnings({"unchecked", "rawtypes"})
        RecordingContext() {
            when(context.registerService(any(Class.class), any(Object.class), any(Dictionary.class))).thenAnswer(invocation -> {
                final String type = ((Class<?>) invocation.getArgument(0)).getSimpleName();
                events.add("register " + type);
                properties.put(type, invocation.getArgument(2));
                final ServiceRegistration registration = mock(ServiceRegistration.class);
                doAnswer(unregister -> {
                    events.add("unregister " + type);
                    return null;
                }).when(registration).unregister();
                return registration;
            });
        }
    }

    private static BundleModelHolder holder(final ModelBundleFixture fixture) throws Exception {
        return new BundleModelHolder(fixture.name, "1.0.0", fixture.bundle(true, new AtomicInteger()), Collections.emptyList());
    }

    @Test
    void persistedQueryModelIsRegisteredBeforeTheModelServices() throws Exception {
        final RecordingContext recording = new RecordingContext();
        new BundleModelRegistrations(recording.context).registerModels(holder(withQuery));

        assertEquals(List.of(
                "register " + PersistedQueryModel.class.getSimpleName(),
                "register " + AsmModel.class.getSimpleName(),
                "register " + MeasureModel.class.getSimpleName(),
                "register " + ExpressionModel.class.getSimpleName()), recording.events);
    }

    @Test
    void persistedQueryModelIsUnregisteredAfterTheModelServices() throws Exception {
        final RecordingContext recording = new RecordingContext();
        final BundleModelRegistrations registrations = new BundleModelRegistrations(recording.context);
        final BundleModelHolder holder = holder(withQuery);
        registrations.registerModels(holder);
        recording.events.clear();

        registrations.unregisterModels(holder);

        assertEquals(List.of(
                "unregister " + ExpressionModel.class.getSimpleName(),
                "unregister " + MeasureModel.class.getSimpleName(),
                "unregister " + AsmModel.class.getSimpleName(),
                "unregister " + PersistedQueryModel.class.getSimpleName()), recording.events);
    }

    @Test
    void persistedQueryModelCarriesTheModelNameAndTheDigests() throws Exception {
        final RecordingContext recording = new RecordingContext();
        final BundleModelHolder holder = holder(withQuery);
        new BundleModelRegistrations(recording.context).registerModels(holder);

        final Dictionary<String, ?> properties = recording.properties.get(PersistedQueryModel.class.getSimpleName());
        assertEquals(withQuery.name, properties.get(BundleModelRegistrations.PERSISTED_QUERY_MODEL_NAME));
        assertEquals("name", BundleModelRegistrations.PERSISTED_QUERY_MODEL_NAME, "the key every model service carries");
        assertEquals(holder.getAsmDigest(), properties.get(BundleModelRegistrations.ASM_DIGEST));
        assertEquals(holder.getMeasureDigest(), properties.get(BundleModelRegistrations.MEASURE_DIGEST));
        assertEquals(holder.getExpressionDigest(), properties.get(BundleModelRegistrations.EXPRESSION_DIGEST));
        assertEquals("asmDigest", BundleModelRegistrations.ASM_DIGEST);
        assertEquals("measureDigest", BundleModelRegistrations.MEASURE_DIGEST);
        assertEquals("expressionDigest", BundleModelRegistrations.EXPRESSION_DIGEST);
        // the model services of the same bundle carry the same name property, which the DAO activators filter on
        assertEquals(withQuery.name, recording.properties.get(AsmModel.class.getSimpleName()).get("name"));
    }

    @Test
    void bundleWithoutTheQueryArtifactRegistersNoPersistedQueryModel() throws Exception {
        final RecordingContext recording = new RecordingContext();
        final BundleModelRegistrations registrations = new BundleModelRegistrations(recording.context);
        final BundleModelHolder holder = holder(withoutQuery);

        registrations.registerModels(holder);
        registrations.unregisterModels(holder);

        assertFalse(recording.events.stream().anyMatch(e -> e.contains(PersistedQueryModel.class.getSimpleName())), recording.events.toString());
        assertTrue(recording.events.contains("register " + AsmModel.class.getSimpleName()));
        assertNull(recording.properties.get(PersistedQueryModel.class.getSimpleName()));
    }
}
