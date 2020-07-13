package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.RelationKind;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;
import java.util.Arrays;

public class CRUD_Object_Relation implements TestObject {
    private static final String TEST_TOPIC = "CRUD_Object_Relation";

    private static final StringType String = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
    private static final NumericType Integer = NumericTypeBuilder.create().withName("Integer").withPrecision(10).withScale(0).build();

    /*
        STORED - S
        MAPPED - M
        DERIVED - D
        TRANSIENT - T

        NOTE: Relation from EntityType can only target EntityType

        |-------------|-------------|-------------|-------------|
        | FROM / WHAT | ASSOCIATION | AGGREGATION | COMPOSITION |
        |-------------|-------------|-------------|-------------|
        | ENTITY      |    S*, D*   |             |      S      |
        |-------------|-------------|-------------|-------------|
        | MAPPED TO   |     M, D    |   M, D, T   |             |
        |-------------|-------------|-------------|-------------|
        | UNMAPPED TO |      D      |    D, T     |             |
        |-------------|-------------|-------------|-------------|
    */

    @Override
    public void buildEsmModel() {
        entity2entityStored();
        entity2entityDerived();
    }

    private void entity2entityStored() {
        final String MODEL_NAME = TEST_TOPIC + "_e2eStored";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Arrays.asList(String));

        final EntityType entityType1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(Arrays.asList(
                        DataMemberBuilder.create()
                                .withName("storedAttribute")
                                .withDataType(String)
                                .withRequired(true)
                                .withMemberType(MemberType.STORED)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedAttribute")
                                .withDataType(String)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression("'apple'")
                                .build()
                ))
                .build();
        entityType1.setMapping(MappingBuilder.create().withTarget(entityType1).build());
        namespaceElements.add(entityType1);

        final EntityType entityType = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("entity1")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.STORED)
                                .withLower(0)
                                .withUpper(1)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("entity1s")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.STORED)
                                .withLower(0)
                                .withUpper(-1)
                                .build()
                ))
                .build();
        entityType.setMapping(MappingBuilder.create().withTarget(entityType).build());
        namespaceElements.add(entityType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity")
                                .withTarget(entityType)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + entityType.getName())
                                .withLower(0)
                                .withUpper(-1)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity1")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + entityType1.getName())
                                .withLower(0)
                                .withUpper(-1)
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);
    }

    private void entity2entityDerived() {
        final String MODEL_NAME = TEST_TOPIC + "_e2eDerived";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Arrays.asList(Integer));

        final EntityType entityType1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withDataType(Integer)
                        .withRequired(true)
                        .withMemberType(MemberType.STORED)
                        .build())
                .build();
        entityType1.setMapping(MappingBuilder.create().withTarget(entityType1).build());
        namespaceElements.add(entityType1);

        final EntityType entityType = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("derivedRelation")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityType1.getName() + "!filter(e | e.number > 5)")
                                .withLower(0)
                                .withUpper(1)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("derivedRelations")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityType1.getName() + "!filter(e | e.number > 5)")
                                .withLower(0)
                                .withUpper(-1)
                                .build()
                ))
                .build();
        entityType.setMapping(MappingBuilder.create().withTarget(entityType).build());
        namespaceElements.add(entityType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity")
                                .withTarget(entityType)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityType.getName())
                                .withLower(0)
                                .withUpper(-1)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity1")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityType1.getName())
                                .withLower(0)
                                .withUpper(-1)
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);
    }

    private static void build(String modelName, ArrayList<NamespaceElement> namespaceElements) {
        Model model = ModelBuilder.create()
                .withName(modelName)
                .withElements(namespaceElements)
                .build();

        EsmModel esmModel = EsmModel.buildEsmModel()
                .name(modelName)
                .build();
        esmModel.addContent(model);

        TestObject.saveEsmModel(esmModel);
    }
}
