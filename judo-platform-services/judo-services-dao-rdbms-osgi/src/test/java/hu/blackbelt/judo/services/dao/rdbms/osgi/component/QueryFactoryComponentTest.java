package hu.blackbelt.judo.services.dao.rdbms.osgi.component;

/*-
 * #%L
 * JUDO Services RDBMS Data Access Objects (for OSGi runtime)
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

import ch.qos.logback.classic.Level;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilderConfig;
import hu.blackbelt.judo.meta.expression.builder.jql.asm.AsmJqlExtractor;
import hu.blackbelt.judo.meta.query.QueryModelInfo;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.query.QueryFactory;
import hu.blackbelt.judo.runtime.core.query.QueryModelLoadOrBuild;
import hu.blackbelt.judo.tatami.asm2query.PersistedQueryModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;

import java.util.Arrays;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static hu.blackbelt.judo.services.dao.rdbms.osgi.component.ModelFixture.bindingCount;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link QueryFactoryComponent}: the query factory is restored from the persisted query model of the model bundle or built,
 * by {@link QueryModelLoadOrBuild}, under each mode and state of the artifact.
 * See change: persisted-query-model (task 1.3; TP-26 (unit part), TP-44 and TP-45 (unit parts), TP-63 (component part)).
 */
class QueryFactoryComponentTest {

    static ModelFixture modelA;
    static ModelFixture modelB;
    static ModelFixture preChange;

    @BeforeAll
    static void buildModels() {
        modelA = ModelFixture.build(ModelFixture.DEMO, false, true);
        modelB = ModelFixture.build("demoB", false, true);
        preChange = ModelFixture.build(ModelFixture.DEMO, true, false);
    }

    enum Artifact { VALID, ABSENT, CORRUPT, STALE }

    /** One component over the live models of one model bundle, with a bundle context recording the registered factory. */
    private static final class Harness {
        final QueryFactoryComponent component = new QueryFactoryComponent();
        final BundleContext bundleContext = mock(BundleContext.class);
        final ComponentContext componentContext = mock(ComponentContext.class);
        final ServiceRegistration<?> registration = mock(ServiceRegistration.class);
        final AtomicReference<QueryFactory> registered = new AtomicReference<>();
        final AtomicInteger opened = new AtomicInteger();
        final ModelFixture.Live live;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Harness(final ModelFixture fixture, final String mode) {
            live = fixture.load();
            component.asmModel = live.asm;
            component.measureModel = live.measure;
            component.expressionModel = live.expression;
            component.dataTypeManager = mock(DataTypeManager.class);

            final Dictionary<String, Object> properties = new Hashtable<>();
            properties.put("judo.model.name", fixture.name);
            if (mode != null) {
                properties.put(QueryFactoryComponent.QUERY_MODEL_MODE, mode);
            }
            when(componentContext.getProperties()).thenReturn(properties);
            when(componentContext.getBundleContext()).thenReturn(bundleContext);
            when(bundleContext.registerService(eq(QueryFactory.class), any(QueryFactory.class), any(Dictionary.class)))
                    .thenAnswer(invocation -> {
                        registered.set(invocation.getArgument(1));
                        return registration;
                    });
        }

        /** Bind the persisted query model of the model bundle in the given state, the way DS binds the registered service. */
        Harness artifact(final ModelFixture fixture, final Artifact artifact) {
            switch (artifact) {
                case VALID:
                    component.setPersistedQueryModel(fixture.locator(fixture.query, opened), fixture.serviceProperties());
                    break;
                case CORRUPT:
                    component.setPersistedQueryModel(fixture.locator(Arrays.copyOf(fixture.query, 300), opened), fixture.serviceProperties());
                    break;
                case STALE:
                    final java.util.Map<String, Object> stale = fixture.serviceProperties();
                    stale.put(QueryFactoryComponent.EXPRESSION_DIGEST, "0".repeat(64));
                    component.setPersistedQueryModel(fixture.locator(fixture.query, opened), stale);
                    break;
                case ABSENT:
                default:
                    break;
            }
            return this;
        }
    }

    private static String modelNameOf(final QueryFactory queryFactory) {
        for (org.eclipse.emf.ecore.EObject object : queryFactory.getQueryModel().getResource().getContents()) {
            if (object instanceof QueryModelInfo) {
                return ((QueryModelInfo) object).getModelName();
            }
        }
        return queryFactory.getQueryModel().getName();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Mode x state
    // ---------------------------------------------------------------------------------------------------------------

    @ParameterizedTest(name = "{0} / {1}")
    @CsvSource({
            "auto,  VALID,   RESTORED",
            "auto,  ABSENT,  BUILT",
            "auto,  CORRUPT, BUILT",
            "auto,  STALE,   BUILT",
            "load,  VALID,   RESTORED",
            "load,  ABSENT,  FAILS",
            "load,  CORRUPT, FAILS",
            "load,  STALE,   FAILS",
            "build, VALID,   BUILT",
            "build, ABSENT,  BUILT",
            "build, CORRUPT, BUILT",
            "build, STALE,   BUILT",
    })
    void modeAndArtifactState(final String mode, final Artifact artifact, final String expected) {
        final Harness harness = new Harness(modelA, mode).artifact(modelA, artifact);

        try (LogCapture log = new LogCapture(QueryModelLoadOrBuild.class)) {
            switch (expected) {
                case "RESTORED":
                    harness.component.activate(harness.componentContext);
                    assertNotNull(harness.registered.get());
                    assertTrue(harness.registered.get().isRestored(), "the factory is restored from the persisted query model");
                    assertEquals(modelA.name, modelNameOf(harness.registered.get()));
                    assertEquals(1, harness.opened.get());
                    assertTrue(log.only(Level.INFO).stream().anyMatch(m -> m.startsWith("Persisted query model restored") && m.contains(modelA.name)), log.only(Level.INFO).toString());
                    assertTrue(log.warnings().isEmpty(), log.warnings().toString());
                    break;
                case "BUILT":
                    harness.component.activate(harness.componentContext);
                    assertNotNull(harness.registered.get(), "the QueryFactory service is registered");
                    assertFalse(harness.registered.get().isRestored(), "the query model is built");
                    assertEquals(modelA.name, harness.registered.get().getQueryModel().getName());
                    if ("build".equals(mode)) {
                        assertEquals(0, harness.opened.get(), "in build mode the artifact is never opened");
                    }
                    break;
                default:
                    final IllegalStateException failure = assertThrows(IllegalStateException.class,
                            () -> harness.component.activate(harness.componentContext));
                    assertTrue(failure.getMessage().startsWith("Query model mode is load, but"), failure.getMessage());
                    assertNull(harness.registered.get(), "no QueryFactory service is registered when the activation fails");
                    final String reason = failure.getMessage();
                    switch (artifact) {
                        case ABSENT:
                            assertTrue(reason.contains("missing"), reason);
                            break;
                        case CORRUPT:
                            assertTrue(reason.contains("restoring the saved query model failed"), reason);
                            break;
                        default:
                            assertTrue(reason.contains("expressionDigest mismatch"), reason);
                    }
            }
        }
    }

    @Test
    void autoFallbackLogsAtInfoWhenTheArtifactIsAbsentAndWarnsWhenItIsUnusable() {
        try (LogCapture log = new LogCapture(QueryModelLoadOrBuild.class)) {
            final Harness absent = new Harness(modelA, "auto").artifact(modelA, Artifact.ABSENT);
            absent.component.activate(absent.componentContext);
            assertTrue(log.only(Level.INFO).stream().anyMatch(m -> m.contains("is not used, the query model is built") && m.contains("missing")), log.only(Level.INFO).toString());
            assertTrue(log.warnings().isEmpty(), "an absent artifact is not a warning: " + log.warnings());
        }
        try (LogCapture log = new LogCapture(QueryModelLoadOrBuild.class)) {
            final Harness stale = new Harness(modelA, "auto").artifact(modelA, Artifact.STALE);
            stale.component.activate(stale.componentContext);
            assertTrue(log.warnings().stream().anyMatch(m -> m.contains("expressionDigest mismatch")), log.warnings().toString());
        }
    }

    @Test
    void modeDefaultsToAutoWhenNotConfigured() {
        final Harness harness = new Harness(modelA, null).artifact(modelA, Artifact.VALID);
        harness.component.activate(harness.componentContext);
        assertTrue(harness.registered.get().isRestored());
    }

    @Test
    void unknownModeFailsTheActivation() {
        final Harness harness = new Harness(modelA, "sometimes").artifact(modelA, Artifact.VALID);
        final IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> harness.component.activate(harness.componentContext));
        assertTrue(failure.getMessage().contains("sometimes"), failure.getMessage());
        assertNull(harness.registered.get());
    }

    @Test
    void restoredFactoryIsTheOneOfTheArtifactNotTheLastBuilt() {
        // a built factory and a restored one over the same model describe the same query model
        final Harness built = new Harness(modelA, "build").artifact(modelA, Artifact.VALID);
        built.component.activate(built.componentContext);
        final Harness restored = new Harness(modelA, "auto").artifact(modelA, Artifact.VALID);
        restored.component.activate(restored.componentContext);

        assertFalse(built.registered.get().isRestored());
        assertTrue(restored.registered.get().isRestored());
        assertEquals(built.registered.get().getQueryModel().getName(), restored.registered.get().getQueryModel().getName());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Two model bundles (TP-26, unit part)
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    void twoModelBundlesRestoreTheirOwnArtifact() {
        final Harness a = new Harness(modelA, "auto").artifact(modelA, Artifact.VALID);
        final Harness b = new Harness(modelB, "auto").artifact(modelB, Artifact.VALID);

        try (LogCapture log = new LogCapture(QueryModelLoadOrBuild.class)) {
            a.component.activate(a.componentContext);
            b.component.activate(b.componentContext);

            assertTrue(a.registered.get().isRestored());
            assertTrue(b.registered.get().isRestored());
            assertEquals(modelA.name, modelNameOf(a.registered.get()));
            assertEquals(modelB.name, modelNameOf(b.registered.get()));
            assertEquals(1, a.opened.get());
            assertEquals(1, b.opened.get());
            final java.util.List<String> info = log.only(Level.INFO);
            assertTrue(info.stream().anyMatch(m -> m.startsWith("Persisted query model restored") && m.endsWith("(model " + modelA.name + ")")), info.toString());
            assertTrue(info.stream().anyMatch(m -> m.startsWith("Persisted query model restored") && m.endsWith("(model " + modelB.name + ")")), info.toString());
            assertTrue(log.warnings().isEmpty(), "no digest warning: " + log.warnings());
        }
    }

    @Test
    void anArtifactOfAnotherModelBundleIsNotUsed() {
        // B is given A's artifact (and A's digests): it must not restore it
        final Harness b = new Harness(modelB, "auto");
        b.component.setPersistedQueryModel(modelA.locator(modelA.query, b.opened), modelA.serviceProperties());

        try (LogCapture log = new LogCapture(QueryModelLoadOrBuild.class)) {
            b.component.activate(b.componentContext);
            assertFalse(b.registered.get().isRestored());
            assertEquals(modelB.name, b.registered.get().getQueryModel().getName());
            assertFalse(log.warnings().isEmpty(), "the mismatch is reported");
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Fallback of a model bundle built before the change (TP-63, component part)
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    void modelBundleBuiltBeforeTheChangeBuildsAtBootInAuto() {
        final Harness harness = new Harness(preChange, "auto");
        assertNull(preChange.query, "a bundle built before the change has no query model file");

        // what the holder does at load: JQL extraction with lambda scope false, which keeps the true-built bindings
        final long before = bindingCount(harness.live.expression.getResourceSet());
        final JqlExpressionBuilderConfig config = new JqlExpressionBuilderConfig();
        config.setResolveOnlyCurrentLambdaScope(false);
        new AsmJqlExtractor(harness.live.asm.getResourceSet(), harness.live.measure.getResourceSet(),
                harness.live.expression.getResourceSet(), config).extractExpressions();
        assertTrue(before > 0);
        assertEquals(before, bindingCount(harness.live.expression.getResourceSet()), "binding count unchanged by the extraction");

        try (LogCapture log = new LogCapture(QueryModelLoadOrBuild.class)) {
            harness.component.activate(harness.componentContext);

            assertNotNull(harness.registered.get());
            assertFalse(harness.registered.get().isRestored(), "the query model is built at boot");
            assertEquals(preChange.name, harness.registered.get().getQueryModel().getName());
            assertTrue(log.only(Level.INFO).stream().anyMatch(m -> m.contains("Persisted query model of " + preChange.name + " is not used")
                    && m.contains("the saved query model is missing")), "INFO: the query artifact is absent: " + log.only(Level.INFO));
            assertTrue(log.warnings().isEmpty(), log.warnings().toString());
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Lifecycle (TP-45, unit part)
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void activatesOnceAndDeactivatesWithoutReactivating() {
        final Harness harness = new Harness(modelA, "auto").artifact(modelA, Artifact.VALID);

        harness.component.activate(harness.componentContext);
        verify(harness.bundleContext, times(1)).registerService(eq(QueryFactory.class), any(QueryFactory.class), any(Dictionary.class));
        verify(harness.registration, never()).unregister();

        // deployment order on undeploy: the component goes (model services unregistered), then the persisted query model
        harness.component.deactivate();
        verify(harness.registration, times(1)).unregister();
        final PersistedQueryModel bound = harness.component.persistedQueryModel;
        harness.component.unsetPersistedQueryModel(bound);

        assertNull(harness.component.persistedQueryModel, "the reference is released");
        verify(harness.bundleContext, times(1)).registerService(eq(QueryFactory.class), any(QueryFactory.class), any(Dictionary.class));
    }

    @Test
    void optionalReferenceIsBoundAndUnboundWithItsProperties() {
        final QueryFactoryComponent component = new QueryFactoryComponent();
        final PersistedQueryModel locator = modelA.locator(modelA.query, new AtomicInteger());

        component.setPersistedQueryModel(locator, modelA.serviceProperties());
        assertEquals(locator, component.persistedQueryModel);
        assertEquals(modelA.asmDigest, component.persistedQueryModelProperties.get(QueryFactoryComponent.ASM_DIGEST));

        component.unsetPersistedQueryModel(modelA.locator(modelA.query, new AtomicInteger()));
        assertEquals(locator, component.persistedQueryModel, "only the bound service is unbound");
        component.unsetPersistedQueryModel(locator);
        assertNull(component.persistedQueryModel);
        assertTrue(component.persistedQueryModelProperties.isEmpty());
    }
}
