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
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilderConfig;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExtractor;
import hu.blackbelt.judo.meta.expression.builder.jql.asm.AsmJqlExtractor;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.query.QueryModelInfo;
import hu.blackbelt.judo.tatami.asm2query.PersistedQueryModel;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.osgi.framework.Bundle;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static hu.blackbelt.judo.services.model.bundle.deployer.ModelBundleFixture.bindingCount;
import static hu.blackbelt.judo.services.model.bundle.deployer.ModelBundleFixture.objectsOf;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link BundleModelHolder}: digests, query artifact locator and the lambda-{@code false} extraction.
 * See change: persisted-query-model (tasks 1.1; TP-58, TP-63 holder part).
 */
class BundleModelHolderTest {

    /** The model build after persisted-query-model: lambda {@code false} expression model, query model written. */
    static ModelBundleFixture current;
    /** A model bundle built before it: {@code true}-built expression model, no query model. */
    static ModelBundleFixture preChange;

    @BeforeAll
    static void buildBundles() {
        current = ModelBundleFixture.build(false, true);
        preChange = ModelBundleFixture.build(true, false);
    }

    /** The extraction the holder made: the configuration it was given and the expression model around it. */
    private static final class Capture {
        final AtomicReference<JqlExpressionBuilderConfig> config = new AtomicReference<>();
        final AtomicInteger extractions = new AtomicInteger();
        long bindingsBefore = -1;
        long bindingsAfter = -1;
        Set<EObject> objectsBefore;

        BundleModelHolder.JqlExtractorFactory factory() {
            return (AsmModel asmModel, MeasureModel measureModel, ExpressionModel expressionModel, JqlExpressionBuilderConfig builderConfig) -> {
                config.set(builderConfig);
                final JqlExtractor real = new AsmJqlExtractor(asmModel.getResourceSet(), measureModel.getResourceSet(),
                        expressionModel.getResourceSet(), builderConfig);
                return () -> {
                    extractions.incrementAndGet();
                    final ResourceSet expressions = expressionModel.getResourceSet();
                    bindingsBefore = bindingCount(expressions);
                    objectsBefore = objectsOf(expressions);
                    final ResourceSet result = real.extractExpressions();
                    bindingsAfter = bindingCount(expressions);
                    return result;
                };
            };
        }
    }

    private static BundleModelHolder load(final ModelBundleFixture fixture, final boolean withMeasure, final AtomicInteger queryOpened,
                                          final Capture capture) throws Exception {
        final Bundle bundle = fixture.bundle(withMeasure, queryOpened);
        return new BundleModelHolder(fixture.name, "1.0.0", bundle, Collections.emptyList(), capture.factory());
    }

    @Test
    void locatesTheQueryArtifactWithoutOpeningIt() throws Exception {
        final AtomicInteger opened = new AtomicInteger();
        final BundleModelHolder holder = load(current, true, opened, new Capture());

        assertTrue(holder.getPersistedQueryModel().isPresent(), "the bundle carries model/<name>-query.model");
        final PersistedQueryModel locator = holder.getPersistedQueryModel().get();
        assertEquals(current.name, locator.getName());
        assertEquals(0, opened.get(), "the holder only locates the query model file, it never opens it");

        try (InputStream in = locator.openStream()) {
            assertArrayEquals(current.query, in.readAllBytes(), "the locator serves the file of the bundle");
        }
        assertEquals(1, opened.get(), "the file is opened by whoever decides, once per openStream");
    }

    @Test
    void bundleWithoutTheQueryArtifactHasNoLocatorAndLoads() throws Exception {
        final BundleModelHolder holder = load(preChange, true, new AtomicInteger(), new Capture());

        assertTrue(holder.getPersistedQueryModel().isEmpty(), "no model/<name>-query.model, no locator");
        assertTrue(holder.getAsmModel().isPresent());
        assertTrue(holder.getMeasureModel().isPresent());
        assertTrue(holder.getExpressionModel().isPresent());
    }

    @Test
    void digestsAreTheSha256OfTheCompleteFiles() throws Exception {
        final BundleModelHolder holder = load(current, true, new AtomicInteger(), new Capture());

        assertEquals(QueryModelPersistence.sha256Hex(current.asm), holder.getAsmDigest());
        assertEquals(QueryModelPersistence.sha256Hex(current.measure), holder.getMeasureDigest());
        assertEquals(QueryModelPersistence.sha256Hex(current.expression), holder.getExpressionDigest(),
                "the expression digest is the file's, not the in-memory model's after the extraction");
    }

    @Test
    void digestCoversTheWholeFileEvenWhenTheParserStopsEarly() throws Exception {
        // the same asm model followed by trailing bytes the XMI parser never reads
        final byte[] withTrailer = new byte[current.asm.length + 4096];
        System.arraycopy(current.asm, 0, withTrailer, 0, current.asm.length);
        java.util.Arrays.fill(withTrailer, current.asm.length, withTrailer.length, (byte) ' ');
        final ModelBundleFixture padded = new ModelBundleFixture(current.name, withTrailer, current.measure, current.expression, current.query);

        final BundleModelHolder holder = load(padded, true, new AtomicInteger(), new Capture());

        assertEquals(QueryModelPersistence.sha256Hex(withTrailer), holder.getAsmDigest());
    }

    @Test
    void noMeasureModelMeansTheMeasureDigestIsNone() throws Exception {
        final Capture capture = new Capture();
        final BundleModelHolder holder = load(current, false, new AtomicInteger(), capture);

        assertTrue(holder.getMeasureModel().isEmpty());
        assertEquals("none", holder.getMeasureDigest());
        assertEquals(QueryModelPersistence.NO_DIGEST, holder.getMeasureDigest());
        assertEquals(QueryModelPersistence.sha256Hex(current.asm), holder.getAsmDigest());
        assertEquals(0, capture.extractions.get(), "without a measure model there is no extraction (as before)");
    }

    /** TP-58: shared expression setting. */
    @Test
    void holderExtractsWithLambdaScopeFalseAndAddsNoBinding() throws Exception {
        final Capture capture = new Capture();
        final BundleModelHolder holder = load(current, true, new AtomicInteger(), capture);

        assertEquals(1, capture.extractions.get());
        assertNotNull(capture.config.get());
        assertFalse(capture.config.get().isResolveOnlyCurrentLambdaScope(),
                "the extraction configuration resolves lambda scopes like the false-built expression model (design D4)");

        assertTrue(capture.bindingsBefore > 0, "the model carries the bindings of its expressions");
        assertEquals(capture.bindingsBefore, capture.bindingsAfter, "extraction over a false-built expression model adds no binding");
        assertEquals(capture.bindingsBefore, bindingCount(holder.getExpressionModel().get().getResourceSet()));
    }

    /** TP-58: every expression reference of the saved query model resolves to an object present before the extraction. */
    @Test
    void queryModelExpressionReferencesResolveToObjectsPresentBeforeTheExtraction() throws Exception {
        final Capture capture = new Capture();
        final BundleModelHolder holder = load(current, true, new AtomicInteger(), capture);
        final ExpressionModel expressionModel = holder.getExpressionModel().get();
        assertTrue(objectsOf(expressionModel.getResourceSet()).containsAll(capture.objectsBefore),
                "the extraction only appends: nothing present before it is gone");

        final QueryModelPersistence.LoadResult loaded;
        try (InputStream in = holder.getPersistedQueryModel().get().openStream()) {
            loaded = QueryModelPersistence.load(current.name, in, holder.getAsmModel().get().getResource(), expressionModel.getResource());
        }
        assertEquals(0, loaded.getUnresolvedProxyCount(), "no unresolved reference: " + loaded.getUnresolvedProxySamples());

        final QueryModelInfo info = loaded.getInfo();
        assertTrue(QueryModelPersistence.checkStamps(info, holder.getAsmModel().get().getName(), holder.getAsmDigest(),
                holder.getMeasureDigest(), holder.getExpressionDigest()).isEmpty(),
                "the holder's digests match the stamps of the artifact written next to the files");

        int checked = 0;
        final List<String> notPresentBefore = new ArrayList<>();
        final List<EObject> roots = new ArrayList<>();
        roots.add(info);
        for (TreeIterator<EObject> it = info.eAllContents(); it.hasNext(); ) {
            roots.add(it.next());
        }
        for (EObject object : roots) {
            for (EReference reference : object.eClass().getEAllReferences()) {
                if (reference.isContainment() || !object.eIsSet(reference)) {
                    continue;
                }
                final Object value = object.eGet(reference, true);
                final List<?> targets = value instanceof List ? (List<?>) value : Collections.singletonList(value);
                for (Object target : targets) {
                    if (target instanceof EObject && ((EObject) target).eResource() == expressionModel.getResource()) {
                        checked++;
                        if (!capture.objectsBefore.contains(target)) {
                            notPresentBefore.add(reference.getName() + " -> " + target);
                        }
                    }
                }
            }
        }
        assertTrue(checked > 0, "the query model refers to expression objects");
        assertTrue(notPresentBefore.isEmpty(), "expression references to objects the extraction appended: " + notPresentBefore);
    }

    /** TP-63 (holder part): a bundle built before the change loads and builds as today. */
    @Test
    void preChangeBundleLoadsWithItsBindingsKept() throws Exception {
        final Capture capture = new Capture();
        final BundleModelHolder holder = load(preChange, true, new AtomicInteger(), capture);

        assertTrue(holder.getPersistedQueryModel().isEmpty(), "a bundle built before this change has no query model file");
        assertEquals(1, capture.extractions.get());
        assertFalse(capture.config.get().isResolveOnlyCurrentLambdaScope());
        assertTrue(capture.bindingsBefore > 0);
        assertEquals(capture.bindingsBefore, capture.bindingsAfter,
                "the extraction skips what is bound already: a true-built model keeps its bindings, none is added");
        assertEquals(QueryModelPersistence.sha256Hex(preChange.expression), holder.getExpressionDigest());
    }

    @Test
    void defaultExtractionConfigIsLambdaScopeFalse() {
        assertFalse(BundleModelHolder.extractionConfig().isResolveOnlyCurrentLambdaScope());
    }

    @Test
    void publicConstructorLoadsTheBundle() throws Exception {
        final BundleModelHolder holder = new BundleModelHolder(current.name, "1.0.0", current.bundle(true, new AtomicInteger()),
                Collections.emptyList());
        assertTrue(holder.getAsmModel().isPresent());
        assertTrue(holder.getPersistedQueryModel().isPresent());
        assertNull(holder.getKeycloakModel().orElse(null));
    }
}
