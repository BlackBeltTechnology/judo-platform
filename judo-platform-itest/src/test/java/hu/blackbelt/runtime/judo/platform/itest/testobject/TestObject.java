package hu.blackbelt.runtime.judo.platform.itest.testobject;

import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.junit.jupiter.api.Assertions.fail;

public interface TestObject {
    String TARGET_TEST_CLASSES = "target/test-classes";

    void buildEsmModel();

    @Deprecated
    static void saveEsmModel(EsmModel esmModel) {
        try {
            final File modelFile = new File(TARGET_TEST_CLASSES, esmModel.getName() + "-esm.model");
            esmModel.saveEsmModel(esmSaveArgumentsBuilder()
                    .file(modelFile)
                    .build());
        } catch (IOException e) {
            fail("Unable to save model", e);
        } catch (EsmModel.EsmValidationException e) {
            fail("Esm model is not valid", e);
        }
    }

    static void build(final String modelName, final ArrayList<NamespaceElement> namespaceElements) {
        final Model model = ModelBuilder.create()
                .withName(modelName)
                .withElements(namespaceElements)
                .build();

        final EsmModel esmModel = EsmModel.buildEsmModel()
                .name(modelName)
                .build();
        esmModel.addContent(model);

        try {
            final File modelFile = new File(TARGET_TEST_CLASSES, esmModel.getName() + "-esm.model");
            esmModel.saveEsmModel(esmSaveArgumentsBuilder()
                    .file(modelFile)
                    .build());
        } catch (IOException e) {
            fail("Unable to save model", e);
        } catch (EsmModel.EsmValidationException e) {
            fail("Esm model is not valid", e);
        }
    }

    static String lowerFirst(final String s) {
        return s.substring(0, 1).toLowerCase() + s.substring(1);
    }

}
