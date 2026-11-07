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

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.expression.binding.Binding;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.psm.data.Attribute;
import hu.blackbelt.judo.meta.psm.data.EntityType;
import hu.blackbelt.judo.meta.psm.derived.DataProperty;
import hu.blackbelt.judo.meta.psm.namespace.Model;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.psm.type.StringType;
import hu.blackbelt.judo.meta.query.runtime.QueryModel;
import hu.blackbelt.judo.tatami.asm2expression.Asm2ExpressionConfiguration;
import hu.blackbelt.judo.tatami.asm2expression.Asm2ExpressionWork;
import hu.blackbelt.judo.tatami.asm2query.Asm2QueryWork;
import hu.blackbelt.judo.tatami.asm2query.PersistedQueryModel;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.psm2asm.Psm2AsmWork;
import hu.blackbelt.judo.tatami.psm2measure.Psm2MeasureWork;
import hu.blackbelt.model.northwind.Demo;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Hashtable;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.LoadArguments.asmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.SaveArguments.asmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.loadAsmModel;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.LoadArguments.expressionLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.SaveArguments.expressionSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.loadExpressionModel;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.LoadArguments.measureLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.SaveArguments.measureSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.loadMeasureModel;
import static hu.blackbelt.judo.meta.psm.data.util.builder.DataBuilders.newAttributeBuilder;
import static hu.blackbelt.judo.meta.psm.data.util.builder.DataBuilders.newEntityTypeBuilder;
import static hu.blackbelt.judo.meta.psm.derived.util.builder.DerivedBuilders.newDataExpressionTypeBuilder;
import static hu.blackbelt.judo.meta.psm.derived.util.builder.DerivedBuilders.newDataPropertyBuilder;
import static hu.blackbelt.judo.meta.psm.namespace.util.builder.NamespaceBuilders.newModelBuilder;
import static hu.blackbelt.judo.meta.psm.service.util.builder.ServiceBuilders.newMappedTransferObjectTypeBuilder;
import static hu.blackbelt.judo.meta.psm.service.util.builder.ServiceBuilders.newTransferAttributeBuilder;
import static hu.blackbelt.judo.meta.psm.type.util.builder.TypeBuilders.newStringTypeBuilder;

/**
 * The files of a Northwind model bundle (ASM, measure, expression and optionally query model) written the way the model
 * build writes them (the query model last, stamping the digests of the files written before it), and the live models loaded
 * from them the way {@code BundleModelHolder} loads a model bundle. See change: persisted-query-model.
 */
final class ModelFixture {

    /** The name of the Northwind model: the other names get a tiny model (the Northwind expressions refer to their model name). */
    static final String DEMO = "demo";

    final String name;
    final byte[] asm;
    final byte[] measure;
    final byte[] expression;
    /** {@code null} when the model bundle has no query model. */
    final byte[] query;
    final String asmDigest;
    final String measureDigest;
    final String expressionDigest;

    private ModelFixture(final String name, final byte[] asm, final byte[] measure, final byte[] expression, final byte[] query) {
        this.name = name;
        this.asm = asm;
        this.measure = measure;
        this.expression = expression;
        this.query = query;
        this.asmDigest = QueryModelPersistence.sha256Hex(asm);
        this.measureDigest = QueryModelPersistence.sha256Hex(measure);
        this.expressionDigest = QueryModelPersistence.sha256Hex(expression);
    }

    /**
     * @param name            name of the model (the Northwind PSM renamed)
     * @param lambdaScopeOnly lambda scope setting of the expression model build: {@code false} is the build after
     *                        persisted-query-model, {@code true} a model bundle built before it
     * @param withQuery       write the query model (a bundle built before the change has none)
     */
    static ModelFixture build(final String name, final boolean lambdaScopeOnly, final boolean withQuery) {
        try {
            final PsmModel psmModel = DEMO.equals(name) ? new Demo().fullDemo() : tinyModel(name);
            final TransformationContext context = new TransformationContext(name);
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
            if (!name.equals(asmModel.getName())) {
                throw new IllegalStateException("The model is called " + asmModel.getName() + ", not " + name);
            }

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
            return new ModelFixture(name, asmOut.toByteArray(), measureOut.toByteArray(), expressionOut.toByteArray(), queryBytes);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** A small model with one stored and one derived attribute (and so one expression), called {@code name}. */
    private static PsmModel tinyModel(final String name) {
        final StringType stringType = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        final Attribute nameAttribute = newAttributeBuilder().withName("name").withDataType(stringType).build();
        final DataProperty label = newDataPropertyBuilder().withName("label").withDataType(stringType)
                .withGetterExpression(newDataExpressionTypeBuilder().withExpression("self.name + '!'")).build();
        final EntityType person = newEntityTypeBuilder().withName("Person").withAttributes(nameAttribute).build();
        person.getDataProperties().add(label);
        final Model model = newModelBuilder().withName(name)
                .withElements(stringType, person, newMappedTransferObjectTypeBuilder().withName("PersonDTO")
                        .withEntityType(person)
                        .withAttributes(newTransferAttributeBuilder().withName("name").withDataType(stringType).withBinding(nameAttribute).build())
                        .withAttributes(newTransferAttributeBuilder().withName("label").withDataType(stringType).withBinding(label).build())
                        .build())
                .build();
        final PsmModel psmModel = PsmModel.buildPsmModel().build();
        psmModel.addContent(model);
        return psmModel;
    }

    /** The models of a model bundle as the holder loads them. */
    static final class Live {
        final AsmModel asm;
        final MeasureModel measure;
        final ExpressionModel expression;

        Live(final AsmModel asm, final MeasureModel measure, final ExpressionModel expression) {
            this.asm = asm;
            this.measure = measure;
            this.expression = expression;
        }
    }

    Live load() {
        try {
            final AsmModel asmModel = loadAsmModel(asmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(asm)));
            final MeasureModel measureModel = loadMeasureModel(measureLoadArgumentsBuilder()
                    .name(asmModel.getName()).version(asmModel.getVersion()).inputStream(new ByteArrayInputStream(measure)));
            final ExpressionModel expressionModel = loadExpressionModel(expressionLoadArgumentsBuilder()
                    .name(asmModel.getName()).version(asmModel.getVersion()).inputStream(new ByteArrayInputStream(expression)));
            return new Live(asmModel, measureModel, expressionModel);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** A locator of the given artifact bytes; {@code opened} counts the calls of its stream supplier. */
    PersistedQueryModel locator(final byte[] bytes, final AtomicInteger opened) {
        return new PersistedQueryModel(name, () -> {
            opened.incrementAndGet();
            return new ByteArrayInputStream(bytes);
        });
    }

    /** The service properties {@code BundleModelRegistrations} puts on the {@link PersistedQueryModel} service. */
    Map<String, Object> serviceProperties() {
        final Map<String, Object> properties = new Hashtable<>();
        properties.put("name", name);
        properties.put(QueryFactoryComponent.ASM_DIGEST, asmDigest);
        properties.put(QueryFactoryComponent.MEASURE_DIGEST, measureDigest);
        properties.put(QueryFactoryComponent.EXPRESSION_DIGEST, expressionDigest);
        return properties;
    }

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
}
