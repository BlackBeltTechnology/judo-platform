package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.epsilon.runtime.execution.exceptions.ScriptExecutionException;
import hu.blackbelt.epsilon.runtime.execution.impl.Slf4jLog;
import hu.blackbelt.judo.meta.esm.accesspoint.Access;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccessBuilder;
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
import static java.util.Arrays.stream;
import static java.util.stream.Collectors.toList;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public interface ITest {
    // COMING SOON TODO use __signedIdentifier instead of __identifier during operation calls on entities
    // COMING SOON TODO remove old accessTo relations and use accesses
    // PAUSED TODO test all relations with lower cardinality 1, too
    // TODO test mixin with unmapped to as parent
    // TODO test enums as attributes, too
    // TODO test transferred data on derived aggregations (on query)
    // TODO test target defined relations, too
    // TODO test mapping filter
    // TODO improve collection relations' operations testing (ex.: bidirectional association), especially set operation
    // T O D O consider refactoring search algorithm (getIndex) used to locate entities in jsonData
    //      -> get entity variable name as parameter instead of id

    String ACCESS_POINT = "AccessPoint";
    String ACTOR = "Actor";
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
            assertTrue(esmModel.isValid(), esmModel.getDiagnosticsAsString());
            validateEsm(new Slf4jLog(log), esmModel, calculateEsmValidationScriptURI());
            final File modelFile = new File(TARGET_TEST_CLASSES, esmModel.getName() + "-esm.model");
            esmModel.saveEsmModel(esmSaveArgumentsBuilder()
                    .file(modelFile)
                    .build());
            // tatami transformation
            // save to ... -> copy to deploy karaf
        } catch(IOException e) {
            fail("Unable to save model", e);
        } catch(EsmValidationException | ScriptExecutionException | URISyntaxException e) {
            fail("Esm model is not valid", e);
        }
    }

    /////////////////////////////////////////
    // HELPERS

    @NonNull
    static String toLowerFirst(final String s) {
        return s.substring(0, 1).toLowerCase() + s.substring(1);
    }

    // HELPERS
    /////////////////////////////////////////
    // ENTITY CREATORS

    @NonNull
    static EntityType createEntity(final String name, final EntityType... parents) {
        final EntityType entityType = EntityTypeBuilder.create()
                .withName(name)
                .withGeneralizations(
                        stream(parents).map(e -> GeneralizationBuilder.create().withTarget(e).build()).collect(toList()))
                .build();
        entityType.setMapping(MappingBuilder.create().withTarget(entityType).build());
        return entityType;
    }

    @NonNull
    static EntityType createEntityWithStringAttribute(final String name, final EntityType... parents) {
        final EntityType entityType = createEntity(name, parents);
        entityType.getAttributes().add(DataMemberBuilder.create()
                .withName("stringAttr")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(STRING)
                .build());
        entityType.setMapping(MappingBuilder.create().withTarget(entityType).build());
        return entityType;
    }

    @NonNull
    static EntityType createEntityWithIntegerAttribute(final String name, final EntityType... parents) {
        final EntityType entityType = createEntity(name, parents);
        entityType.getAttributes().add(DataMemberBuilder.create()
                .withName("integerAttr")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(INTEGER)
                .build());
        entityType.setMapping(MappingBuilder.create().withTarget(entityType).build());
        return entityType;
    }

    // ENTITY CREATORS
    /////////////////////////////////////////
    // TRANSFER OBJECT CREATORS

    @NonNull
    static TransferObjectType createMappedTransferObject(final EntityType mapping, final TransferObjectType... parents) {
        return TransferObjectTypeBuilder.create()
                .withName("Transfer" + mapping.getName())
                .withGeneralizations(
                        stream(parents).map(e -> GeneralizationBuilder.create().withTarget(e).build()).collect(toList()))
                .withMapping(MappingBuilder.create().withTarget(mapping).build())
                .build();
    }

    @NonNull
    static TransferObjectType createUnmappedTransferObject(final String name) {
        return TransferObjectTypeBuilder.create().withName(name).build();
    }

    @NonNull
    static TransferObjectType createMappedTransferObjectWithMappedAttribute(
            final EntityType mapTarget, final DataMember mappedAttribute, final TransferObjectType... parents) {
        final TransferObjectType mappedTransferObject = createMappedTransferObject(mapTarget, parents);
        mappedTransferObject.getAttributes().add(DataMemberBuilder.create()
                .withName(mappedAttribute.getName())
                .withBinding(mappedAttribute)
                .withRequired(mappedAttribute.isRequired())
                .withMemberType(MAPPED)
                .withDataType(mappedAttribute.getDataType())
                .build());
        return mappedTransferObject;
    }

    // TRANSFER OBJECT CREATORS
    /////////////////////////////////////////
    // RELATION CREATORS

    enum Crud {CREATE, UPDATE, DELETE}

    @NonNull
    static Access createRelationDefinedAccessTo(final TransferObjectType target, final Crud... crud) {
        return AccessBuilder.create()
                .withName("accessTo" + target.getName())
                .withTarget(target)
                .withLower(0)
                .withUpper(-1)
                .withCreateable(asList(crud).contains(CREATE))
                .withUpdateable(asList(crud).contains(UPDATE))
                .withDeleteable(asList(crud).contains(DELETE))
                .withTargetDefinedCRUD(false)
                .build();
    }

    @NonNull
    static Access createTargetDefinedAccessTo(final TransferObjectType target) {
        return AccessBuilder.create()
                .withName("accessTo" + target.getName())
                .withTarget(target)
                .withLower(0)
                .withUpper(-1)
                .withTargetDefinedCRUD(true)
                .build();
    }

    @NonNull
    @Deprecated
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

    // RELATION CREATORS
    /////////////////////////////////////////
    // OPERATION CREATORS

    @NonNull
    static Operation createDeleteAllOperation(final String MODEL_NAME, final EntityType... entities) {
        if(entities.length == 0) throw new RuntimeException("\"deleteAll\" operation's body cannot be empty");

        final StringBuilder operationBodyBuilder = new StringBuilder();
        stream(entities).forEach(e -> operationBodyBuilder.append(format("delete %s::%s\n", MODEL_NAME, e.getName())));

        return OperationBuilder.create()
                .withName("deleteAll")
                .withBinding("")
                .withOperationType(STATIC)
                .withStateful(true)
                .withCustomImplementation(false)
                .withBody(operationBodyBuilder.toString())
                .build();
    }

}
