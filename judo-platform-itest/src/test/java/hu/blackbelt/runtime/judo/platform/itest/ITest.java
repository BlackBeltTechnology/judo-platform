package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.epsilon.runtime.execution.exceptions.ScriptExecutionException;
import hu.blackbelt.epsilon.runtime.execution.impl.Slf4jLog;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.EsmValidationException;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.runtime.EsmEpsilonValidator.calculateEsmValidationScriptURI;
import static hu.blackbelt.judo.meta.esm.runtime.EsmEpsilonValidator.validateEsm;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.junit.jupiter.api.Assertions.fail;

public interface ITest {
    // TODO test all relations with lower cardinality 1, too
    // TODO improve collection relations' operations testing (ex.: bidirectional association), especially set operation
    // TODO use new linear search algorithm in postman tests
    // TODO rename requests: CRUD sth through [ENTITY_NAME] relation -> CRUD sth through [RELATION NAME] relation
    // TODO test mapping filter
    // T O D O check when using code snippet and presence of an entity is tested, index is checked instead if "indexth" element
    String ACCESS_POINT = "AccessPoint";
    String TARGET_TEST_CLASSES = "target/test-classes";
    StringType String = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
    NumericType Integer = NumericTypeBuilder.create().withName("Integer").withPrecision(10).withScale(0).build();

    static void build(final String modelName, final ArrayList<NamespaceElement> namespaceElements, Logger log) {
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
            validateEsm(new Slf4jLog(log), esmModel, calculateEsmValidationScriptURI());
            esmModel.saveEsmModel(esmSaveArgumentsBuilder()
                    .file(modelFile)
                    .build());
        } catch (IOException e) {
            fail("Unable to save model", e);
        } catch (EsmValidationException | ScriptExecutionException | URISyntaxException e) {
            fail("Esm model is not valid", e);
        }
    }

    static String toLowerFirst(final String s) {
        return s.substring(0, 1).toLowerCase() + s.substring(1);
    }

}
