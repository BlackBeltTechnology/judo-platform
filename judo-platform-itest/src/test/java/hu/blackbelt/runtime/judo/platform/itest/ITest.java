package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.EsmValidationException;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.junit.jupiter.api.Assertions.fail;

public interface ITest {
    String ACCESS_POINT = "AccessPoint";
    String TARGET_TEST_CLASSES = "target/test-classes";
    StringType String = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
    NumericType Integer = NumericTypeBuilder.create().withName("Integer").withPrecision(10).withScale(0).build();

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
        } catch (EsmValidationException e) {
            fail("Esm model is not valid", e);
        }
    }

    // TODO improve
    static String camelCase(final String s) {
        return s.substring(0, 1).toLowerCase() + s.substring(1);
    }

}
