package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Operations_single implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Operations_single")
    public void testCRUDObjectOperations() {
        final String MODEL_NAME = "CRUD_Object_Operations_single";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        ///////////////////////////////////////////
        // ENTITY_B ///////////////////////////////
        final EntityType entity_B = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(STORED)
                        .withDataType(Integer)
                        .build())
                .build();
        entity_B.setMapping(MappingBuilder.create().withTarget(entity_B).build());
        namespaceElements.add(entity_B);

        ///////////////////////////////////////////
        // ENTITY_A ///////////////////////////////
        final EntityType entity_A = EntityTypeBuilder.create()
                .withName("Entity_A")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(STORED)
                        .withDataType(Integer)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("emptyAssignmentOperation")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("var " + MODEL_NAME + "::" + entity_B.getName() + "[] e = " +
                                        MODEL_NAME + "::" + entity_B.getName() + "\n")
                                .build(),
                        OperationBuilder.create()
                                .withName("increaseAttribute")
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("this.number = this.number + 1")
                                .build(),
                        OperationBuilder.create()
                                .withName("increaseParamNumber")
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entity_B)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("" +
                                        "input.number = input.number + 1\n" +
                                        "\n" +
                                        "return input\n")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entity_B)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build(),
                        OperationBuilder.create()
                                .withName("returnInput")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entity_B)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entity_B)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()
                ))
                .build();
        entity_A.setMapping(MappingBuilder.create().withTarget(entity_A).build());
        namespaceElements.add(entity_A);

        ///////////////////////////////////////////
        // ENTITY_D ///////////////////////////////
        final DataMember entity_D_number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build();

        final EntityType entity_D = EntityTypeBuilder.create()
                .withName("Entity_D")
                .withAttributes(entity_D_number)
                .build();
        entity_D.setMapping(MappingBuilder.create().withTarget(entity_D).build());
        namespaceElements.add(entity_D);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_D //////////////////////
        final TransferObjectType transferEntity_D = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity_D.getName())
                .withMapping(MappingBuilder.create().withTarget(entity_D).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withMemberType(MemberType.MAPPED)
                        .withBinding(entity_D_number)
                        .withDataType(Integer)
                        .withRequired(true)
                        .build())
                .build();
        namespaceElements.add(transferEntity_D);

        ///////////////////////////////////////////
        // ENTITY_C ///////////////////////////////
        final DataMember entity_C_number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build();

        final Operation entity_C_emptyAssignmentOperation = OperationBuilder.create()
                .withName("emptyAssignmentOperation")
                .withBinding("")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withBody("var " + MODEL_NAME + "::" + entity_B.getName() + "[] e = " +
                        MODEL_NAME + "::" + entity_B.getName() + "\n")
                .build();

        final Operation entity_C_increaseAttribute = OperationBuilder.create()
                .withName("increaseAttribute")
                .withBinding("")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withBody("this.number = this.number + 1")
                .build();

        final Operation entity_C_increaseParamNumber = OperationBuilder.create()
                .withName("increaseParamNumber")
                .withBinding("")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(entity_D)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .withBody("" +
                        "input.number = input.number + 1\n" +
                        "\n" +
                        "return input\n")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(entity_D)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .build();

        final Operation entity_C_returnInput = OperationBuilder.create()
                .withName("returnInput")
                .withBinding("")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(entity_D)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .withBody("return input")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(entity_D)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .build();

        final EntityType entity_C = EntityTypeBuilder.create()
                .withName("Entity_C")
                .withAttributes(entity_C_number)
                .withOperations(asList(
                        entity_C_emptyAssignmentOperation,
                        entity_C_increaseAttribute,
                        entity_C_increaseParamNumber,
                        entity_C_returnInput
                ))
                .build();
        entity_C.setMapping(MappingBuilder.create().withTarget(entity_C).build());
        namespaceElements.add(entity_C);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_C //////////////////////
        final TransferObjectType transferEntity_C = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity_C.getName())
                .withMapping(MappingBuilder.create().withTarget(entity_C).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(MAPPED)
                        .withBinding(entity_C_number)
                        .withDataType(Integer)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("emptyAssignmentOperation")
                                .withBinding("emptyAssignmentOperation")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(OperationType.MAPPED)
                                .withBody("var " + MODEL_NAME + "::" + entity_D.getName() + "[] e = " +
                                        MODEL_NAME + "::" + entity_D.getName() + "\n")
                                .build(),
                        OperationBuilder.create()
                                .withName("increaseAttribute")
                                .withBinding("increaseAttribute")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(OperationType.MAPPED)
                                .build(),
                        OperationBuilder.create()
                                .withName("increaseParamNumber")
                                .withBinding("increaseParamNumber")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(OperationType.MAPPED)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(transferEntity_D.getMapping().getTarget())
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("" +
                                        "input.number = input.number + 1\n" +
                                        "\n" +
                                        "return input\n")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(transferEntity_D.getMapping().getTarget())
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build(),
                        OperationBuilder.create()
                                .withName("returnInput")
                                .withBinding("returnInput")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(OperationType.MAPPED)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(transferEntity_D.getMapping().getTarget())
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(transferEntity_D.getMapping().getTarget())
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()
                ))
                .build();
        namespaceElements.add(transferEntity_C);

        ///////////////////////////////////////////
        // ACCESS_POINT ///////////////////////////
        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("emptyAssignmentOperation")
                                .withBinding("emptyAssignmentOperation")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withBody("var " + MODEL_NAME + "::" + entity_D.getName() + "[] e = " +
                                        MODEL_NAME + "::" + entity_D.getName() + "\n")
                                .build(),
                        OperationBuilder.create()
                                .withName("deleteAll")
                                .withBinding("")
                                .withOperationType(STATIC)
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withBody("" +
                                        "delete " + MODEL_NAME + "::" + entity_A.getName() + "\n" +
                                        "delete " + MODEL_NAME + "::" + entity_B.getName() + "\n" +
                                        "delete " + MODEL_NAME + "::" + entity_C.getName() + "\n" +
                                        "delete " + MODEL_NAME + "::" + entity_D.getName() + "\n")
                                .build(),
                        OperationBuilder.create()
                                .withName("increaseParamNumber")
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(transferEntity_D)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("" +
                                        "input.number = input.number + 1\n" +
                                        "\n" +
                                        "return input\n")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(transferEntity_D)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build(),
                        OperationBuilder.create()
                                .withName("returnInput")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(transferEntity_D)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(transferEntity_D)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()
                ))
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entity_A.getName())
                                .withTarget(entity_A)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entity_A.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entity_B.getName())
                                .withTarget(entity_B)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entity_B.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntity_C.getName())
                                .withTarget(transferEntity_C)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity_C.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntity_D.getName())
                                .withTarget(transferEntity_D)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity_D.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

}
