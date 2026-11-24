package hu.blackbelt.runtime.judo.platform.itest.persistence;

/*-
 * #%L
 * JUDO Platform Karaf itest
 * %%
 * Copyright (C) 2018 - 2024 BlackBelt Technology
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

import hu.blackbelt.judo.meta.psm.data.Attribute;
import hu.blackbelt.judo.meta.psm.data.EntityType;
import hu.blackbelt.judo.meta.psm.namespace.Model;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.psm.type.StringType;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSetupParameters;
import hu.blackbelt.judo.tatami.workflow.PsmDefaultWorkflow;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static hu.blackbelt.judo.meta.psm.data.util.builder.DataBuilders.newAttributeBuilder;
import static hu.blackbelt.judo.meta.psm.data.util.builder.DataBuilders.newEntityTypeBuilder;
import static hu.blackbelt.judo.meta.psm.namespace.util.builder.NamespaceBuilders.newModelBuilder;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.SaveArguments.psmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.psm.service.util.builder.ServiceBuilders.newMappedTransferObjectTypeBuilder;
import static hu.blackbelt.judo.meta.psm.service.util.builder.ServiceBuilders.newTransferAttributeBuilder;
import static hu.blackbelt.judo.meta.psm.type.util.builder.TypeBuilders.newStringTypeBuilder;

/**
 * Driver-side generator of the model bundles of {@link SchemaCompatibilityKarafTest}: a tiny model ({@code Person} with a
 * {@code name} attribute), and the same model with one more column ({@code Person.nickname}). Both carry the real RDBMS
 * and Liquibase models of the HSQLDB dialect. Runs in the test driver JVM only. See change:
 * rdbms-incremental-without-epsilon (stopgap).
 */
public final class SchemaModelBundles {

    /** Name of the model. */
    public static final String MODEL = "schemacompat";

    private static final String DIALECT = "hsqldb";

    /** The shape of the model. */
    public enum Shape {
        /** Model M. */
        BASE,
        /** Model M plus one column. */
        EXTRA_COLUMN
    }

    private SchemaModelBundles() {
    }

    /**
     * @return the bundle jar of the model shape, generating the model files
     */
    public static File bundle(final File workDir, final Shape shape) throws Exception {
        final File modelDir = new File(new File(workDir, "generated"), MODEL + "-" + shape.name().toLowerCase());
        generate(modelDir, shape);
        final File jar = new File(new File(workDir, "bundles"), MODEL + "-" + shape.name().toLowerCase() + ".jar");
        jar.getParentFile().mkdirs();
        pack(jar, modelDir, shape);
        return jar;
    }

    /** @return the symbolic name of the bundle of the shape */
    public static String symbolicName(final Shape shape) {
        return MODEL + "-" + shape.name().toLowerCase();
    }

    private static void generate(final File modelDir, final Shape shape) throws Exception {
        if (modelDir.exists()) {
            try (java.util.stream.Stream<Path> files = Files.walk(modelDir.toPath())) {
                files.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            }
        }
        modelDir.mkdirs();
        final File psmFile = new File(modelDir, MODEL + "-psm.model");
        psm(shape).savePsmModel(psmSaveArgumentsBuilder().file(psmFile));
        final PsmDefaultWorkflow workflow = new PsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .psmModelSourceURI(psmFile.toURI())
                .ignorePsm2MeasureTrace(true)
                .ignoreEsm2PsmTrace(true)
                .validateModels(true)
                .dialectList(Collections.singletonList(DIALECT)));
        final WorkReport report = workflow.startDefaultWorkflow();
        if (!WorkStatus.COMPLETED.equals(report.getStatus())) {
            throw new IllegalStateException("The model build of " + MODEL + " failed", report.getError());
        }
        DefaultWorkflowSave.saveModels(workflow.getTransformationContext(), modelDir, Collections.singletonList(DIALECT));
    }

    private static PsmModel psm(final Shape shape) {
        final StringType stringType = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        final Attribute nameAttribute = newAttributeBuilder().withName("name").withDataType(stringType).build();
        final EntityType person = newEntityTypeBuilder().withName("Person").withAttributes(nameAttribute).build();
        if (shape == Shape.EXTRA_COLUMN) {
            person.getAttributes().add(newAttributeBuilder().withName("nickname").withDataType(stringType).build());
        }
        final Model model = newModelBuilder().withName(MODEL)
                .withElements(stringType, person, newMappedTransferObjectTypeBuilder().withName("PersonDTO")
                        .withEntityType(person)
                        .withAttributes(newTransferAttributeBuilder().withName("name").withDataType(stringType).withBinding(nameAttribute).build())
                        .build())
                .build();
        final PsmModel psmModel = PsmModel.buildPsmModel().build();
        psmModel.addContent(model);
        return psmModel;
    }

    private static void pack(final File jar, final File modelDir, final Shape shape) throws IOException {
        final Manifest manifest = new Manifest();
        final Attributes main = manifest.getMainAttributes();
        main.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        main.putValue("Bundle-ManifestVersion", "2");
        main.putValue("Bundle-SymbolicName", symbolicName(shape));
        main.putValue("Bundle-Version", "1.0.0");
        main.putValue("Judo-Models", "name=" + MODEL + ";version=1.0.0");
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
                out.putNextEntry(new JarEntry("model/" + file.getName()));
                out.write(Files.readAllBytes(file.toPath()));
                out.closeEntry();
            }
        }
    }
}
