package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.lowerFirst;
import static java.util.Arrays.asList;

public class CRUD_Object_Inheritance_normal implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_normal")
    public void testCRUDObjectInheritancenormal() {
        final String MODEL_NAME = "CRUD_Object_Inheritance_normal";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(Integer, String));

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withRequired(true)
                        .withMemberType(STORED)
                        .withDataType(String)
                        .build())
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final EntityType entityParent = EntityTypeBuilder.create()
                .withName("Entity_Parent")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withRequired(true)
                        .withMemberType(STORED)
                        .withDataType(String)
                        .build())
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(lowerFirst(entityB.getName()))
                        .withTarget(entityB)
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build())
                .withOperations(OperationBuilder.create()
                        .withName("returnInput")
                        .withBinding("")
                        .withStateful(false)
                        .withCustomImplementation(false)
                        .withOperationType(INSTANCE)
                        .withInput(ParameterBuilder.create()
                                .withTarget(entityB)
                                .withLower(1)
                                .withUpper(1)
                                .withName("input")
                                .build())
                        .withBody("return input")
                        .withOutput(ParameterBuilder.create()
                                .withTarget(entityB)
                                .withLower(1)
                                .withUpper(1)
                                .withName("output")
                                .build())
                        .build())
                .build();
        entityParent.setMapping(MappingBuilder.create().withTarget(entityParent).build());
        namespaceElements.add(entityParent);

        final EntityType entityDerived = EntityTypeBuilder.create()
                .withName("Entity_Derived")
                .withGeneralizations(GeneralizationBuilder.create().withTarget(entityParent).build())
                .build();
        entityDerived.setMapping(MappingBuilder.create().withTarget(entityDerived).build());
        namespaceElements.add(entityDerived);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(OperationBuilder.create()
                        .withName("deleteAll")
                        .withBinding("")
                        .withCustomImplementation(false)
                        .withStateful(true)
                        .withOperationType(STATIC)
                        .withBody("" +
                                "delete " + MODEL_NAME + "::" + entityB.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityDerived.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityParent.getName() + "\n")
                        .build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityB.getName())
                                .withTarget(entityB)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityB.getName())
                                .withLower(0)
                                .withUpper(-1)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityParent.getName())
                                .withTarget(entityParent)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityParent.getName())
                                .withLower(0)
                                .withUpper(-1)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityDerived.getName())
                                .withTarget(entityDerived)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityDerived.getName())
                                .withLower(0)
                                .withUpper(-1)
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);

    }

}
