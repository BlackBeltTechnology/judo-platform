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
import hu.blackbelt.judo.meta.expression.binding.Binding;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.query.runtime.QueryModel;
import hu.blackbelt.judo.tatami.asm2expression.Asm2ExpressionConfiguration;
import hu.blackbelt.judo.tatami.asm2expression.Asm2ExpressionWork;
import hu.blackbelt.judo.tatami.asm2query.Asm2QueryWork;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.psm2asm.Psm2AsmWork;
import hu.blackbelt.judo.tatami.psm2measure.Psm2MeasureWork;
import hu.blackbelt.model.northwind.Demo;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.osgi.framework.Bundle;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.SaveArguments.asmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.SaveArguments.expressionSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.SaveArguments.measureSaveArgumentsBuilder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The files of a Northwind model bundle (ASM, measure, expression and optionally query model), written the way the model
 * build writes them ({@code DefaultWorkflowSave}: the query model is written last and stamps the digests of the files
 * written before it), and a {@link Bundle} serving them. See change: persisted-query-model.
 */
final class ModelBundleFixture {

    final String name;
    final byte[] asm;
    final byte[] measure;
    final byte[] expression;
    /** {@code null} when the bundle has no query model. */
    final byte[] query;

    ModelBundleFixture(final String name, final byte[] asm, final byte[] measure, final byte[] expression, final byte[] query) {
        this.name = name;
        this.asm = asm;
        this.measure = measure;
        this.expression = expression;
        this.query = query;
    }

    /**
     * @param lambdaScopeOnly the expression model was built with {@code resolveOnlyCurrentLambdaScope}: {@code false} is the
     *                        build after persisted-query-model, {@code true} a model bundle built before it
     * @param withQuery       write the query model (a bundle built before the change has none)
     */
    static ModelBundleFixture build(final boolean lambdaScopeOnly, final boolean withQuery) {
        try {
            final PsmModel psmModel = new Demo().fullDemo();
            final TransformationContext context = new TransformationContext(psmModel.getName());
            context.put(psmModel);
            new Psm2AsmWork(context).execute();
            new Psm2MeasureWork(context).execute();
            final Asm2ExpressionConfiguration expressionConfiguration = new Asm2ExpressionConfiguration();
            expressionConfiguration.setResolveOnlyCurrentLambdaScope(lambdaScopeOnly);
            context.put(expressionConfiguration);
            new Asm2ExpressionWork(context).execute();
            new Asm2QueryWork(context).execute();

            final AsmModel asmModel = context.getByClass(AsmModel.class).orElseThrow();
            final MeasureModel measureModel = context.getByClass(MeasureModel.class).orElseThrow();
            final ExpressionModel expressionModel = context.getByClass(ExpressionModel.class).orElseThrow();

            final ByteArrayOutputStream asmOut = new ByteArrayOutputStream();
            asmModel.saveAsmModel(asmSaveArgumentsBuilder().validateModel(false).outputStream(asmOut));
            final ByteArrayOutputStream measureOut = new ByteArrayOutputStream();
            measureModel.saveMeasureModel(measureSaveArgumentsBuilder().validateModel(false).outputStream(measureOut));
            final ByteArrayOutputStream expressionOut = new ByteArrayOutputStream();
            expressionModel.saveExpressionModel(expressionSaveArgumentsBuilder().validateModel(false).outputStream(expressionOut));

            byte[] queryBytes = null;
            if (withQuery) {
                final QueryModel queryModel = context.getByClass(QueryModel.class).orElseThrow();
                final ByteArrayOutputStream queryOut = new ByteArrayOutputStream();
                final QueryModelPersistence.SaveResult result = QueryModelPersistence.save(QueryModelPersistence.SaveArguments.saveArguments()
                        .queryModel(queryModel)
                        .asmModel(asmModel)
                        .expressionModel(expressionModel)
                        .asmDigest(QueryModelPersistence.sha256Hex(asmOut.toByteArray()))
                        .measureDigest(QueryModelPersistence.sha256Hex(measureOut.toByteArray()))
                        .expressionDigest(QueryModelPersistence.sha256Hex(expressionOut.toByteArray()))
                        .outputStream(queryOut)
                        .build());
                if (!result.isWritten()) {
                    throw new IllegalStateException("The query model was not saved: " + result.getProblems());
                }
                queryBytes = queryOut.toByteArray();
            }
            return new ModelBundleFixture(asmModel.getName(), asmOut.toByteArray(), measureOut.toByteArray(),
                    expressionOut.toByteArray(), queryBytes);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * A bundle serving the files of this fixture under {@code model/}; {@code queryOpened} counts the streams opened of the
     * query model file.
     *
     * @param withMeasure serve the measure model file
     */
    Bundle bundle(final boolean withMeasure, final AtomicInteger queryOpened) {
        final Map<String, byte[]> files = new HashMap<>();
        files.put("model/" + name + "-asm.model", asm);
        if (withMeasure) {
            files.put("model/" + name + "-measure.model", measure);
        }
        files.put("model/" + name + "-expression.model", expression);
        if (query != null) {
            files.put("model/" + name + "-query.model", query);
        }
        final Bundle bundle = mock(Bundle.class);
        final org.osgi.framework.BundleContext bundleContext = mock(org.osgi.framework.BundleContext.class);
        when(bundleContext.getBundles()).thenReturn(new Bundle[0]);
        when(bundle.getBundleContext()).thenReturn(bundleContext);
        when(bundle.getResource(org.mockito.ArgumentMatchers.anyString())).thenAnswer(invocation -> {
            final String path = invocation.getArgument(0);
            final byte[] bytes = files.get(path);
            if (bytes == null) {
                return null;
            }
            return url(path, bytes, path.endsWith("-query.model") ? queryOpened : new AtomicInteger());
        });
        return bundle;
    }

    private static URL url(final String path, final byte[] bytes, final AtomicInteger opened) throws MalformedURLException {
        return new URL(null, "test:///" + path, new URLStreamHandler() {
            @Override
            protected URLConnection openConnection(final URL url) {
                return new URLConnection(url) {
                    @Override
                    public void connect() {
                    }

                    @Override
                    public java.io.InputStream getInputStream() throws IOException {
                        opened.incrementAndGet();
                        return new ByteArrayInputStream(bytes);
                    }
                };
            }
        });
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Expression model inspection
    // ---------------------------------------------------------------------------------------------------------------

    /**
     * @return number of expression bindings (the objects the JQL extraction adds for the expressions it has not seen)
     */
    static long bindingCount(final ResourceSet expressionResourceSet) {
        long count = 0;
        for (Resource resource : expressionResourceSet.getResources()) {
            for (TreeIterator<EObject> it = resource.getAllContents(); it.hasNext(); ) {
                if (it.next() instanceof Binding) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * @return every object of the resource set, by identity
     */
    static java.util.Set<EObject> objectsOf(final ResourceSet resourceSet) {
        final java.util.Set<EObject> objects = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Resource resource : resourceSet.getResources()) {
            for (TreeIterator<EObject> it = resource.getAllContents(); it.hasNext(); ) {
                objects.add(it.next());
            }
        }
        return objects;
    }
}
