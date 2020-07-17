package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject.build;
import static hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject.lowerFirst;

public class CRUD_Object_Relation implements TestObject {
    private static final String TEST_TOPIC = "CRUD_Object_Relation";

    private static final StringType String = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
    private static final NumericType Integer = NumericTypeBuilder.create().withName("Integer").withPrecision(10).withScale(0).build();

    /*
        STORED - S
        MAPPED - M
        DERIVED - D
        TRANSIENT - T

        NOTE:
          - Relation from EntityType can only target EntityType
          - More than one composition to the same entity cannot exist (even with different cardinalities)

        |-------------|-------------|-------------|-------------|
        | FROM / WHAT | ASSOCIATION | AGGREGATION | COMPOSITION |
        |-------------|-------------|-------------|-------------|
        | ENTITY      |    S*, D*   |             |      S*     |
        |-------------|-------------|-------------|-------------|
        | MAPPED TO   |    M*, D*   |   M, D, T   |             |
        |-------------|-------------|-------------|-------------|
        | UNMAPPED TO |      D      |    D, T     |             |
        |-------------|-------------|-------------|-------------|
    */

    @Override
    public void buildEsmModel() {
        entity2entityStored();
        entity2entityDerived();
        mapped2mappedMapped();
        entity2entityStoredComp();
        mapped2mappedDerived();
    }

    private void entity2entityStored() {
        final String MODEL_NAME = TEST_TOPIC + "_e2eStored";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(String));

        final EntityType entityType1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(DataMemberBuilder.create()
                        .withName("storedAttribute")
                        .withDataType(String)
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

    private void entity2entityDerived() { // TODO modify test after JNG-1522 is fixed
        final String MODEL_NAME = TEST_TOPIC + "_e2eDerived";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(Integer));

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

    private void mapped2mappedMapped() { // TODO modify test after JNG-1524 is fixed
        final String MODEL_NAME = TEST_TOPIC + "_m2mMapped";

        ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(Integer));

        final DataMember number = DataMemberBuilder.create()
                .withName("number")
                .withDataType(Integer)
                .withMemberType(MemberType.STORED)
                .build();

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(number)
                .build();
        Entity1.setMapping(MappingBuilder.create().withTarget(Entity1).build()); // might be removed later
        namespaceElements.add(Entity1);

        final OneWayRelationMember storedAssociation = OneWayRelationMemberBuilder.create()
                .withName("storedAssociation")
                .withTarget(Entity1)
                .withLower(0)
                .withUpper(1)
                .withMemberType(MemberType.STORED)
                .withRelationKind(RelationKind.ASSOCIATION)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();

        final OneWayRelationMember storedAssociations = OneWayRelationMemberBuilder.create()
                .withName("storedAssociations")
                .withTarget(Entity1)
                .withLower(0)
                .withUpper(-1)
                .withMemberType(MemberType.STORED)
                .withRelationKind(RelationKind.ASSOCIATION)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(Arrays.asList(
                        storedAssociation,
                        storedAssociations
                ))
                .build();
        Entity.setMapping(MappingBuilder.create().withTarget(Entity).build()); // might be removed later
        namespaceElements.add(Entity);

        final TransferObjectType TransferEntity1 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity1.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity1).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withDataType(Integer)
                        .withBinding(number)
                        .withMemberType(MemberType.MAPPED)
                        .build())
                .build();
        namespaceElements.add(TransferEntity1);

        final TransferObjectType TransferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity).build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("mappedAssociation")
                                .withTarget(TransferEntity1)
                                .withBinding(storedAssociation)
                                .withLower(0)
                                .withUpper(1)
                                .withMemberType(MemberType.MAPPED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("mappedAssociations")
                                .withTarget(TransferEntity1)
                                .withBinding(storedAssociations)
                                .withLower(0)
                                .withUpper(-1)
                                .withMemberType(MemberType.MAPPED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build()
                ))
                .build();
        namespaceElements.add(TransferEntity);

        // AccessPoint
        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName()
                                )
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + TransferEntity1.getName())
                                .withTarget(TransferEntity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName()
                                )
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);

    }

    private void entity2entityStoredComp() {
        final String MODEL_NAME = TEST_TOPIC + "_e2eComposition";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(String));

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withDataType(String)
                        .withRequired(true)
                        .withMemberType(MemberType.STORED)
                        .build())
                .build();
        Entity1.setMapping(MappingBuilder.create().withTarget(Entity1).build());
        namespaceElements.add(Entity1);

        final EntityType Entity2 = EntityTypeBuilder.create()
                .withName("Entity2")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withDataType(String)
                        .withRequired(true)
                        .withMemberType(MemberType.STORED)
                        .build())
                .build();
        Entity2.setMapping(MappingBuilder.create().withTarget(Entity2).build());
        namespaceElements.add(Entity2);

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity1.getName()) + "Composition")
                                .withTarget(Entity1)
                                .withLower(0)
                                .withUpper(1)
                                .withRelationKind(RelationKind.COMPOSITION)
                                .withMemberType(MemberType.STORED)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity2.getName()) + "Compositions")
                                .withTarget(Entity2)
                                .withLower(0)
                                .withUpper(-1)
                                .withRelationKind(RelationKind.COMPOSITION)
                                .withMemberType(MemberType.STORED)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build()
                ))
                .build();
        Entity.setMapping(MappingBuilder.create().withTarget(Entity).build());
        namespaceElements.add(Entity);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + Entity.getName())
                                .withTarget(Entity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + Entity.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + Entity1.getName())
                                .withTarget(Entity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + Entity1.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + Entity2.getName())
                                .withTarget(Entity2)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + Entity2.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);

    }

    private void mapped2mappedDerived() {
        final String MODEL_NAME = TEST_TOPIC + "_m2mDerived";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(Integer));

        final DataMemberBuilder numberBuilder = DataMemberBuilder.create()
                .withName("number")
                .withDataType(Integer)
                .withRequired(true);

        final DataMember number = numberBuilder
                .withMemberType(MemberType.STORED)
                .build();

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(number)
                .build();
        namespaceElements.add(Entity1);

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .build();
        namespaceElements.add(Entity);

        final TransferObjectType TransferEntity1 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity1.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity1).build())
                .withAttributes(numberBuilder
                        .withMemberType(MemberType.MAPPED)
                        .withBinding(number)
                        .build())
                .build();
        namespaceElements.add(TransferEntity1);

        final OneWayRelationMemberBuilder derivedAssociationBuilder = OneWayRelationMemberBuilder.create()
                .withLower(0)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelationKind(RelationKind.ASSOCIATION)
                .withMemberType(MemberType.DERIVED);

        final TransferObjectType TransferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity).build())
                .withRelations(Arrays.asList(
                        derivedAssociationBuilder
                                .withName(lowerFirst(TransferEntity1.getName()))
                                .withTarget(TransferEntity1)
                                .withUpper(1)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName() +
                                                "!filter(e | e." + number.getName() + " > 5)")
                                .build(),
                        derivedAssociationBuilder
                                .withName(lowerFirst(TransferEntity1.getName()) + "s")
                                .withTarget(TransferEntity1)
                                .withUpper(-1)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName() +
                                                "!filter(e | e." + number.getName() + " > 5)")
                                .build()
                ))
                .build();
        namespaceElements.add(TransferEntity);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        derivedAssociationBuilder
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withUpper(-1)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName())
                                .build(),
                        derivedAssociationBuilder
                                .withName("accessTo" + TransferEntity1.getName())
                                .withTarget(TransferEntity1)
                                .withUpper(-1)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
