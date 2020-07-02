package hu.blackbelt.runtime.judo.platform.itest.testobject;

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;

import java.io.File;
import java.io.IOException;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.junit.jupiter.api.Assertions.fail;

public interface TestObject {
    String TARGET_TEST_CLASSES = "target/test-classes";
    String ACCESSPOINT_NAME = "AccessPoint";

    void buildEsmModel();

    static void saveEsmModel(EsmModel esmModel) {
        try {
            File modelFile = new File(TARGET_TEST_CLASSES, esmModel.getName() + "-esm.model");
            esmModel.saveEsmModel(esmSaveArgumentsBuilder()
                    .file(modelFile)
                    .build());
        } catch (IOException e) {
            fail("Unable to save model", e);
        } catch (EsmModel.EsmValidationException e) {
            fail("Esm model is not valid", e);
        }
    }

}
