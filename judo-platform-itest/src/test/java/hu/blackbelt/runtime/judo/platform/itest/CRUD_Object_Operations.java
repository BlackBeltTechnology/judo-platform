package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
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

        final DataMember number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build();

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(number)
                .build();
        Entity1.setMapping(MappingBuilder.create().withTarget(Entity1).build());
        namespaceElements.add(Entity1);

        final TransferObjectType TransferEntity1 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity1.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity1).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(MAPPED)
                        .withDataType(Integer)
                        .withBinding(number)
                        .build())
                .build();
        namespaceElements.add(TransferEntity1);

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(STORED)
                        .withDataType(Integer)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("squareAttribute")
                                .withBinding("")
                                .withOperationType(INSTANCE)
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withBody("this.number = this.number * this.number;\n")
                                .build(),
                        OperationBuilder.create()
                                .withName(lowerFirst(Entity1.getName()) + "Operation")
                                .withBinding(lowerFirst(Entity1.getName()) + "Operation")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(Entity1)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(Entity1)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input\n") // TODO: add ';' when fixed JNG-1541
                                .build()
                ))
                .build();
        namespaceElements.add(Entity);
        Entity.setMapping(MappingBuilder.create().withTarget(Entity).build());

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("deleteAll")
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withBody("" +
                                        "delete " + MODEL_NAME + "::TransferEntity1\n" +
                                        "delete " + MODEL_NAME + "::Entity\n")
                                .build(),
                        OperationBuilder.create()
                                .withName(lowerFirst(TransferEntity1.getName()) + "Operation")
                                .withBinding(lowerFirst(TransferEntity1.getName()) + "Operation")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(TransferEntity1)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(TransferEntity1)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input\n") // TODO: add ';' when fixed JNG-1541
                                .build()
                ))
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity.getName()) + "s")
                                .withTarget(Entity)
                                .withLower(0)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withCreateable(true)
                                .withGetterExpression(MODEL_NAME + "::" + Entity.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity1.getName()) + "s")
                                .withTarget(Entity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withCreateable(true)
                                .withGetterExpression(MODEL_NAME + "::" + Entity1.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(TransferEntity1.getName()) + "s")
                                .withTarget(TransferEntity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withCreateable(true)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity1.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }

}
