package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.lowerFirst;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

public class CRUD_Object_Operations implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Operations")
    public void testCRUDObjectOperations() {
        final String MODEL_NAME = "CRUD_Object_Operations";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        ///////////////////////////////////////////
        // ENTITY_B ///////////////////////////////
        final EntityType Entity_B = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withMemberType(STORED)
                        .withDataType(Integer)
                        .withRequired(true)
                        .build())
                .build();
        Entity_B.setMapping(MappingBuilder.create().withTarget(Entity_B).build());
        namespaceElements.add(Entity_B);

        ///////////////////////////////////////////
        // ENTITY_A ///////////////////////////////
        final EntityType Entity_A = EntityTypeBuilder.create()
                .withName("Entity_A")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(STORED)
                        .withDataType(Integer)
                        .build())
                .withOperations(asList(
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
                                        .withTarget(Entity_B)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("" +
                                        "input.number = input.number + 1\n" +
                                        "\n" +
                                        "return input\n")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(Entity_B)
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
                                        .withTarget(Entity_B)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(Entity_B)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()
                ))
                .build();
        Entity_A.setMapping(MappingBuilder.create().withTarget(Entity_A).build());
        namespaceElements.add(Entity_A);

        ///////////////////////////////////////////
        // ENTITY_D ///////////////////////////////
        final DataMember Entity_D_number = DataMemberBuilder.create()
                .withName("number")
                .withMemberType(STORED)
                .withDataType(Integer)
                .withRequired(true)
                .build();

        final EntityType Entity_D = EntityTypeBuilder.create()
                .withName("Entity_D")
                .withAttributes(Entity_D_number)
                .build();
        namespaceElements.add(Entity_D);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_D //////////////////////
        final TransferObjectType TransferEntity_D = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity_D.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity_D).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withMemberType(MemberType.MAPPED)
                        .withBinding(Entity_D_number)
                        .withDataType(Integer)
                        .withRequired(true)
                        .build())
                .build();
        namespaceElements.add(TransferEntity_D);

        ///////////////////////////////////////////
        // ENTITY_C ///////////////////////////////
        final DataMember Entity_C_number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build();

        final Operation Entity_C_increaseAttribute = OperationBuilder.create()
                .withName("increaseAttribute")
                .withBinding("")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withBody("this.number = this.number + 1")
                .build();

        final Operation Entity_C_increaseParamNumber = OperationBuilder.create()
                .withName("increaseParamNumber")
                .withBinding("")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(Entity_D)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .withBody("" +
                        "input.number = input.number + 1\n" +
                        "\n" +
                        "return input\n")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(Entity_D)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .build();

        final Operation Entity_C_returnInput = OperationBuilder.create()
                .withName("returnInput")
                .withBinding("")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(Entity_D)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .withBody("return input")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(Entity_D)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .build();

        final EntityType Entity_C = EntityTypeBuilder.create()
                .withName("Entity_C")
                .withAttributes(Entity_C_number)
                .withOperations(asList(
                        Entity_C_increaseAttribute,
                        Entity_C_increaseParamNumber,
                        Entity_C_returnInput
                ))
                .build();
        namespaceElements.add(Entity_C);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_C //////////////////////
        final TransferObjectType TransferEntity_C = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity_C.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity_C).build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("increaseAttribute")
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(MAPPED)
                                .withBinding("increaseAttribute")
                                .build(),
                        OperationBuilder.create()
                                .withName("increaseParamNumber")
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(MAPPED)
                                .withBinding("increaseParamNumber")
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(TransferEntity_D)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("" +
                                        "input.number = input.number + 1\n" +
                                        "\n" +
                                        "return input\n")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(TransferEntity_D)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build(),
                        OperationBuilder.create()
                                .withName("returnInput")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(MAPPED)
                                .withBinding("returnInput")
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(TransferEntity_D)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(TransferEntity_D)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()
                ))
                .build();
        namespaceElements.add(TransferEntity_C);

        ///////////////////////////////////////////
        // ACCESS_POINT ///////////////////////////
        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity_A.getName()) + "s")
                                .withTarget(Entity_A)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + Entity_A.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity_B.getName()) + "s")
                                .withTarget(Entity_B)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + Entity_B.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(TransferEntity_C.getName()) + "s")
                                .withTarget(TransferEntity_C)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity_C.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(TransferEntity_D.getName()) + "s")
                                .withTarget(TransferEntity_D)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity_D.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }

}
