package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.epsilon.runtime.execution.exceptions.ScriptExecutionException;
import hu.blackbelt.epsilon.runtime.execution.impl.Slf4jLog;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.EsmValidationException;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import lombok.NonNull;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.runtime.EsmEpsilonValidator.calculateEsmValidationScriptURI;
import static hu.blackbelt.judo.meta.esm.runtime.EsmEpsilonValidator.validateEsm;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.lang.String.format;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public interface ITest {
    // COMING SOON TODO refactor accesspoints and access relations
    // IN PROGRESS TODO test all relations with lower cardinality 1, too
    // TODO test mixin with unmapped to as parent
    // TODO test transferred data on derived aggregations
    // TODO test target defined relations, too
    // TODO test mapping filter
    // TODO improve collection relations' operations testing (ex.: bidirectional association), especially set operation
    // TODO rename requests: CRUD sth through [ENTITY_NAME] relation -> CRUD sth through [RELATION NAME] relation
    // TODO consider refactoring search algorithm (getIndex) used to locate entities in jsonData
    //      -> get entity variable name as parameter instead of id
    // TODO test enums as attributes, too

    String ACCESS_POINT = "AccessPoint";
    String TARGET_TEST_CLASSES = "target/test-classes";
    StringType STRING = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
    NumericType INTEGER = NumericTypeBuilder.create().withName("Integer").withPrecision(10).withScale(0).build();

    @NonNull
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
            assertTrue(esmModel.isValid(), esmModel.getDiagnosticsAsString());
            validateEsm(new Slf4jLog(log), esmModel, calculateEsmValidationScriptURI());
            esmModel.saveEsmModel(esmSaveArgumentsBuilder()
                    .file(modelFile)
                    .build());
        } catch(IOException e) {
            fail("Unable to save model", e);
        } catch(EsmValidationException | ScriptExecutionException | URISyntaxException e) {
            fail("Esm model is not valid", e);
        }
    }

    @NonNull
    static String toLowerFirst(final String s) {
        return s.substring(0, 1).toLowerCase() + s.substring(1);
    }

    @NonNull
    static EntityType createEntityWithStringAttribute(final String name) {
        return EntityTypeBuilder.create()
                .withName(name)
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withDataType(STRING)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
    }

    @NonNull
    static TransferObjectType createTransferEntityWithMappedAttribute(
            final EntityType mapTarget, final DataMember mappedAttribute) {
        return TransferObjectTypeBuilder.create()
                .withName("Transfer" + mapTarget.getName())
                .withMapping(MappingBuilder.create().withTarget(mapTarget))
                .withAttributes(DataMemberBuilder.create()
                        .withName(mappedAttribute.getName())
                        .withBinding(mappedAttribute)
                        .withRequired(mappedAttribute.isRequired())
                        .withMemberType(MAPPED)
                        .withDataType(mappedAttribute.getDataType())
                        .build())
                .build();
    }

    @NonNull
    static EntityType createEntityWithIntegerAttribute(final String name) {
        return EntityTypeBuilder.create()
                .withName(name)
                .withAttributes(DataMemberBuilder.create()
                        .withName("integerAttr")
                        .withDataType(INTEGER)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
    }

    enum Crud {CREATE, UPDATE, DELETE}

    @NonNull
    static OneWayRelationMember createAccessTo(final String MODEL_NAME, final TransferObjectType target, final Crud... crud) {
        return OneWayRelationMemberBuilder.create()
                .withName("accessTo" + target.getName())
                .withTarget(target)
                .withLower(0)
                .withUpper(-1)
                .withCreateable(asList(crud).contains(CREATE))
                .withUpdateable(asList(crud).contains(UPDATE))
                .withDeleteable(asList(crud).contains(DELETE))
                .withMemberType(DERIVED)
                .withRelationKind(AGGREGATION)
                .withGetterExpression(MODEL_NAME + "::" + target.getMapping().getTarget().getName())
                .build();
    }

    @NonNull
    static Operation createDeleteAllOperation(final String MODEL_NAME, final EntityType... entities) {
        if(entities.length == 0) throw new RuntimeException("\"deleteAll\" operations body cannot be empty");

        final StringBuilder operationBodyBuilder = new StringBuilder();
        for(EntityType entityType: entities) {
            operationBodyBuilder.append(format("delete %s::%s\n", MODEL_NAME, entityType.getName()));
        }
        final String operationBody = operationBodyBuilder.toString();

        return OperationBuilder.create()
                .withName("deleteAll")
                .withBinding("")
                .withOperationType(STATIC)
                .withStateful(true)
                .withCustomImplementation(false)
                .withBody(operationBody)
                .build();
    }

}
