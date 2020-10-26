package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.epsilon.runtime.execution.exceptions.ScriptExecutionException;
import hu.blackbelt.epsilon.runtime.execution.impl.Slf4jLog;
import hu.blackbelt.judo.meta.esm.accesspoint.Access;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccessBuilder;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.Parameter;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.EsmValidationException;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.RelationKind;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import lombok.AllArgsConstructor;
import lombok.NonNull;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.runtime.EsmEpsilonValidator.calculateEsmValidationScriptURI;
import static hu.blackbelt.judo.meta.esm.runtime.EsmEpsilonValidator.validateEsm;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.IOParameter.INPUT;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.IOParameter.OUTPUT;
import static java.util.Arrays.asList;
import static java.util.Arrays.stream;
import static java.util.stream.Collectors.toList;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public interface ITest {
    // TODO improve relation itests + refactor
    //      + on relation [0..x] : if the number of relation content equals to "x" then creation is not allowed
    //      + on relation [x..x] (x > 0) only instance update is allowed
    // TODO test query sort
    // TODO revert deleted previously known as invalid itests

    String ACCESS_POINT = "AccessPoint";
    String ACTOR = "Actor";
    String MODEL_DESTINATION = "target/test-classes";
    String STRING_TYPE_NAME = "String";
    String INTEGER_TYPE_NAME = "Integer";
    String STRING_ATTRIBUTE_NAME = "stringAttr";
    String INTEGER_ATTRIBUTE_NAME = "integerAttr";
    String ACCESS_PREFIX = "accessTo";
    String DELETE_ALL_OPERATION_NAME = "deleteAll";

    StringType STRING = StringTypeBuilder.create().withName(STRING_TYPE_NAME).withMaxLength(255).build();
    NumericType INTEGER = NumericTypeBuilder.create().withName(INTEGER_TYPE_NAME).withPrecision(10).withScale(0).build();

    @NonNull
    static void build(final String modelName, final ArrayList<NamespaceElement> namespaceElements, final Logger log, boolean saveModel) {
        final Model model = ModelBuilder.create()
                .withName(modelName)
                .withDemoAccessPoint(false)
                .withElements(namespaceElements)
                .build();

        final EsmModel esmModel = EsmModel.buildEsmModel()
                .name(modelName)
                .build();
        esmModel.addContent(model);

        try {
            assertTrue(esmModel.isValid(), esmModel.getDiagnosticsAsString());
            validateEsm(new Slf4jLog(log), esmModel, calculateEsmValidationScriptURI());

            if(saveModel) {
                final File modelFile = new File(MODEL_DESTINATION, esmModel.getName() + "-esm.model");
                esmModel.saveEsmModel(
                        esmSaveArgumentsBuilder()
                                .file(modelFile)
                                .build());
            } else {
                log.warn(modelName + " model itest is disabled");
            }
        } catch(IOException e) {
            fail("Unable to save model", e);
        } catch(EsmValidationException | ScriptExecutionException | URISyntaxException e) {
            fail("Esm model is not valid", e);
        }
    }

    @NonNull
    static void build(final String modelName, final ArrayList<NamespaceElement> namespaceElements, final Logger log) {
        build(modelName, namespaceElements, log, true);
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
    static EntityTypeBuilder createEntity(final String name, final EntityType... parents) {
        final EntityType entityType = EntityTypeBuilder.create()
                .withName(name)
                .withGeneralizations(
                        stream(parents).map(e -> GeneralizationBuilder.create().withTarget(e).build()).collect(toList()))
                .build();
        entityType.setMapping(MappingBuilder.create().withTarget(entityType).build());
        return EntityTypeBuilder.use(entityType);
    }

    @NonNull
    static EntityTypeBuilder createEntityWithStringAttribute(final String name, final EntityType... parents) {
        return createEntity(name, parents)
                .withAttributes(
                        DataMemberBuilder.create()
                                .withName(STRING_ATTRIBUTE_NAME)
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build());
    }

    @NonNull
    static EntityTypeBuilder createEntityWithIntegerAttribute(final String name, final EntityType... parents) {
        return createEntity(name, parents)
                .withAttributes(
                        DataMemberBuilder.create()
                                .withName(INTEGER_ATTRIBUTE_NAME)
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(INTEGER)
                                .build());
    }

    // ENTITY CREATORS
    /////////////////////////////////////////
    // TRANSFER OBJECT CREATORS

    @NonNull
    static TransferObjectTypeBuilder createMappedTransferObject(final EntityType mapping, final TransferObjectType... parents) {
        return TransferObjectTypeBuilder.create()
                .withName("Transfer" + mapping.getName())
                .withGeneralizations(
                        stream(parents).map(e -> GeneralizationBuilder.create().withTarget(e).build()).collect(toList()))
                .withMapping(MappingBuilder.create().withTarget(mapping).build());
    }

    @NonNull
    static TransferObjectTypeBuilder createMappedTransferObjectWithMappedAttributes(final EntityType mapTarget,
                                                                                    final TransferObjectType... parents) {
        return createMappedTransferObject(mapTarget, parents)
                .withAttributes(
                        mapTarget.getAttributes().stream()
                                .map(attribute -> DataMemberBuilder.create()
                                        .withName(attribute.getName())
                                        .withBinding(attribute)
                                        .withRequired(attribute.isRequired())
                                        .withMemberType(MAPPED)
                                        .withDataType(attribute.getDataType())
                                        .withGetterExpression(attribute.getDefaultExpression())
                                        .build())
                                .collect(toList()));
    }

    // TRANSFER OBJECT CREATORS
    /////////////////////////////////////////
    // RELATION CREATORS

    enum Crud {CREATE, UPDATE, DELETE}

    @NonNull
    static Access createRelationDefinedAccessTo(final TransferObjectType target, final Crud... crud) {
        return AccessBuilder.create()
                .withName(ACCESS_PREFIX + target.getName())
                .withTarget(target)
                .withLower(0)
                .withUpper(-1)
                .withCreateable(asList(crud).contains(CREATE))
                .withUpdateable(asList(crud).contains(UPDATE))
                .withDeleteable(asList(crud).contains(DELETE))
                .withTargetDefinedCRUD(false)
                .build();
    }

    // TODO use this...
    @NonNull
    static List<Access> createRelationDefinedAccessTo(final List<TransferObjectType> target, final Crud... crud) {
        assert !target.isEmpty() : "target array cannot be empty";
        return target.stream()
                .map(t -> createRelationDefinedAccessTo(t, crud))
                .collect(toList());
    }

    @NonNull
    static List<Access> createTargetDefinedAccessTo(final List<TransferObjectType> target) {
        return target.stream()
                .map(t -> AccessBuilder.create()
                        .withName(ACCESS_PREFIX + t.getName())
                        .withTarget(t)
                        .withLower(0)
                        .withUpper(-1)
                        .withTargetDefinedCRUD(true)
                        .build())
                .collect(toList());
    }

    @NonNull
    static OneWayRelationMember createMappedRelation(final OneWayRelationMember binding,
                                                     final TransferObjectType target,
                                                     RelationKind relationKind) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withBinding(binding)
                .withMemberType(MAPPED)
                .withRelationKind(relationKind)
                .withLower(binding.getLower())
                .withUpper(binding.getUpper())
                .withReverseCascadeDelete(binding.isReverseCascadeDelete())
                .withTargetDefinedCRUD(binding.isTargetDefinedCRUD())
                .withDeleteable(binding.isDeleteable())
                .withUpdateable(binding.isUpdateable())
                .withCreateable(binding.isCreateable())
                .withGetterExpression(binding.getGetterExpression())
                .build();
    }

    // RELATION CREATORS
    /////////////////////////////////////////
    // OPERATION CREATORS

    @AllArgsConstructor
    class IOParameter {
        public static String INPUT = "input";
        public static String OUTPUT = "output";

        final Parameter input;
        final Parameter output;
    }

    @NonNull // !!! special case -> input and output is the same
    static IOParameter createIOParameter(final TransferObjectType ioTarget, int lower, int upper) {
        return new IOParameter(
                ParameterBuilder.create()
                        .withName(INPUT)
                        .withTarget(ioTarget)
                        .withLower(lower)
                        .withUpper(upper)
                        .build(),
                ParameterBuilder.create()
                        .withName(OUTPUT)
                        .withTarget(ioTarget)
                        .withLower(lower)
                        .withUpper(upper)
                        .build());
    }

    @NonNull
    @Deprecated
    static Operation createDeleteAllOperation(final String MODEL_NAME, final EntityType... entities) {
        assert !asList(entities).isEmpty() : DELETE_ALL_OPERATION_NAME + " operation's body cannot be empty";

        final StringBuilder operationBodyBuilder = new StringBuilder();
        stream(entities).forEach(e -> operationBodyBuilder.append("delete " + MODEL_NAME + "::" + e.getName() + "\n"));

        return OperationBuilder.create()
                .withName(DELETE_ALL_OPERATION_NAME)
                .withBinding("")
                .withOperationType(STATIC)
                .withStateful(true)
                .withCustomImplementation(false)
                .withBody(operationBodyBuilder.toString())
                .build();
    }

}
