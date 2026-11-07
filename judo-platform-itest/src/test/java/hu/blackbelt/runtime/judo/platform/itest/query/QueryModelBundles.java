package hu.blackbelt.runtime.judo.platform.itest.query;

import hu.blackbelt.judo.meta.psm.data.Attribute;
import hu.blackbelt.judo.meta.psm.data.EntityType;
import hu.blackbelt.judo.meta.psm.derived.DataProperty;
import hu.blackbelt.judo.meta.psm.namespace.Model;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.psm.type.StringType;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSetupParameters;
import hu.blackbelt.judo.tatami.workflow.PsmDefaultWorkflow;
import hu.blackbelt.model.northwind.Demo;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static hu.blackbelt.judo.meta.psm.data.util.builder.DataBuilders.newAttributeBuilder;
import static hu.blackbelt.judo.meta.psm.data.util.builder.DataBuilders.newEntityTypeBuilder;
import static hu.blackbelt.judo.meta.psm.derived.util.builder.DerivedBuilders.newDataExpressionTypeBuilder;
import static hu.blackbelt.judo.meta.psm.derived.util.builder.DerivedBuilders.newDataPropertyBuilder;
import static hu.blackbelt.judo.meta.psm.namespace.util.builder.NamespaceBuilders.newModelBuilder;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.SaveArguments.psmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.psm.service.util.builder.ServiceBuilders.newMappedTransferObjectTypeBuilder;
import static hu.blackbelt.judo.meta.psm.service.util.builder.ServiceBuilders.newTransferAttributeBuilder;
import static hu.blackbelt.judo.meta.psm.type.util.builder.TypeBuilders.newStringTypeBuilder;

/**
 * Generates model bundles for the Karaf itests with the model build itself: the default workflow runs the transformations
 * (including ASM to Query) and {@link DefaultWorkflowSave} writes the files, the query model last. The same model
 * is packed in variants: {@code valid}, {@code corrupt} (the query model file is cut), {@code stale} (the expression
 * model file changed after the query model was built) and {@code old} (no query model file, a bundle built before
 * persisted-query-model). Runs in the test driver JVM only. See change: persisted-query-model.
 */
public final class QueryModelBundles {

    /** The Northwind model, called {@code demo}. */
    public static final String DEMO = "demo";
    /** A tiny model. */
    public static final String TINY = "tiny";

    public enum Variant { VALID, CORRUPT, STALE, OLD }

    private static final String DIALECT = "hsqldb";

    private QueryModelBundles() {
    }

    /**
     * @return the bundle jar of a variant of the model, generating the model files when they are not generated yet
     */
    public static File bundle(final File workDir, final String modelName, final Variant variant) throws Exception {
        final File modelDir = new File(new File(workDir, "generated"), modelName);
        if (!new File(modelDir, modelName + "-query.model").isFile()) {
            generate(modelDir, modelName);
        }
        final File jar = new File(new File(workDir, "bundles"), modelName + "-" + variant.name().toLowerCase() + ".jar");
        jar.getParentFile().mkdirs();
        pack(jar, modelDir, modelName, variant);
        return jar;
    }

    private static void generate(final File modelDir, final String modelName) throws Exception {
        if (modelDir.exists()) {
            try (java.util.stream.Stream<Path> files = Files.walk(modelDir.toPath())) {
                files.sorted(java.util.Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            }
        }
        modelDir.mkdirs();
        final PsmModel psmModel = DEMO.equals(modelName) ? new Demo().fullDemo() : tinyModel(modelName);
        final File psmFile = new File(modelDir, modelName + "-psm.model");
        psmModel.savePsmModel(psmSaveArgumentsBuilder().file(psmFile));

        final PsmDefaultWorkflow workflow = new PsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .psmModelSourceURI(psmFile.toURI())
                .ignorePsm2MeasureTrace(true)
                .ignoreEsm2PsmTrace(true)
                .validateModels(true)
                .dialectList(Collections.singletonList(DIALECT)));
        final WorkReport report = workflow.startDefaultWorkflow();
        if (!WorkStatus.COMPLETED.equals(report.getStatus())) {
            throw new IllegalStateException("The model build of " + modelName + " failed", report.getError());
        }
        DefaultWorkflowSave.saveModels(workflow.getTransformationContext(), modelDir, Collections.singletonList(DIALECT));
        if (!new File(modelDir, modelName + "-query.model").isFile()) {
            throw new IllegalStateException("The model build did not write " + modelName + "-query.model: " + Arrays.toString(modelDir.list()));
        }
    }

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

    private static void pack(final File jar, final File modelDir, final String modelName, final Variant variant) throws IOException {
        final Manifest manifest = new Manifest();
        final Attributes main = manifest.getMainAttributes();
        main.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        main.putValue("Bundle-ManifestVersion", "2");
        main.putValue("Bundle-SymbolicName", modelName + "-" + variant.name().toLowerCase());
        main.putValue("Bundle-Version", "1.0.0");
        main.putValue("Judo-Models", "name=" + modelName + ";version=1.0.0");

        final File[] files = modelDir.listFiles();
        if (files == null) {
            throw new IOException("No model files in " + modelDir);
        }
        Arrays.sort(files);
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar.toPath()), manifest)) {
            for (File file : files) {
                if (file.getName().endsWith("-psm.model")) {
                    continue;
                }
                byte[] bytes = Files.readAllBytes(file.toPath());
                if (file.getName().equals(modelName + "-query.model")) {
                    if (variant == Variant.OLD) {
                        continue;
                    }
                    if (variant == Variant.CORRUPT) {
                        bytes = Arrays.copyOf(bytes, 300);
                    }
                }
                if (variant == Variant.STALE && file.getName().equals(modelName + "-expression.model")) {
                    // still a valid model file, but not the one the query model was built over
                    bytes = (new String(bytes, StandardCharsets.UTF_8) + "\n<!-- changed after the query model was built -->\n")
                            .getBytes(StandardCharsets.UTF_8);
                }
                out.putNextEntry(new JarEntry("model/" + file.getName()));
                out.write(bytes);
                out.closeEntry();
            }
        }
    }
}
