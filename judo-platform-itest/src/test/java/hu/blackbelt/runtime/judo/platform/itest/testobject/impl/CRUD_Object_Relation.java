package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.*;
import static hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject.build;
import static hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject.lowerFirst;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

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
        | MAPPED TO   |    M*, D*   |  M*, D^, T  |             |
        |-------------|-------------|-------------|-------------|
        | UNMAPPED TO |      D      |    D, T     |             |
        |-------------|-------------|-------------|-------------|
    */

    @Override
    public void buildEsmModel() {
        entity2entityStored();
        entity2entityDerived();
        mapped2mappedMapped();
        entity2entityStoredComposition();
        mapped2mappedDerived();
        mapped2mappedMappedAggregation();
        mapped2mappedDerivedAggregation();
    }

    private void entity2entityStored() {
        final String MODEL_NAME = TEST_TOPIC + "_e2eStored";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(String));

        final EntityType entityType1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(DataMemberBuilder.create()
                        .withName("storedAttribute")
                        .withDataType(String)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
        entityType1.setMapping(MappingBuilder.create().withTarget(entityType1).build());
        namespaceElements.add(entityType1);

        final EntityType entityType = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("entity1")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(STORED)
                                .withLower(0)
                                .withUpper(1)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("entity1s")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(STORED)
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
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity")
                                .withTarget(entityType)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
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
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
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

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        final EntityType entityType1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withDataType(Integer)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
        entityType1.setMapping(MappingBuilder.create().withTarget(entityType1).build());
        namespaceElements.add(entityType1);

        final EntityType entityType = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("derivedRelation")
                                .withTarget(entityType1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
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
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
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
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity")
                                .withTarget(entityType)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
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
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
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

        ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        final DataMember number = DataMemberBuilder.create()
                .withName("number")
                .withDataType(Integer)
                .withMemberType(STORED)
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
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();

        final OneWayRelationMember storedAssociations = OneWayRelationMemberBuilder.create()
                .withName("storedAssociations")
                .withTarget(Entity1)
                .withLower(0)
                .withUpper(-1)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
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
                        .withMemberType(MAPPED)
                        .build())
                .build();
        namespaceElements.add(TransferEntity1);

        final TransferObjectType TransferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("mappedAssociation")
                                .withTarget(TransferEntity1)
                                .withBinding(storedAssociation)
                                .withLower(0)
                                .withUpper(1)
                                .withMemberType(MAPPED)
                                .withRelationKind(ASSOCIATION)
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
                                .withMemberType(MAPPED)
                                .withRelationKind(ASSOCIATION)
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
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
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
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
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

    private void entity2entityStoredComposition() {
        final String MODEL_NAME = TEST_TOPIC + "_e2eComposition";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(String));

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withDataType(String)
                        .withRequired(true)
                        .withMemberType(STORED)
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
                        .withMemberType(STORED)
                        .build())
                .build();
        Entity2.setMapping(MappingBuilder.create().withTarget(Entity2).build());
        namespaceElements.add(Entity2);

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity1.getName()) + "Composition")
                                .withTarget(Entity1)
                                .withLower(0)
                                .withUpper(1)
                                .withRelationKind(COMPOSITION)
                                .withMemberType(STORED)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity2.getName()) + "Compositions")
                                .withTarget(Entity2)
                                .withLower(0)
                                .withUpper(-1)
                                .withRelationKind(COMPOSITION)
                                .withMemberType(STORED)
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
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + Entity.getName())
                                .withTarget(Entity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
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
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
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
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + Entity2.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);

    }

    private void mapped2mappedDerived() {
        final String MODEL_NAME = TEST_TOPIC + "_m2mDerived";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        final DataMemberBuilder numberBuilder = DataMemberBuilder.create()
                .withName("number")
                .withDataType(Integer)
                .withRequired(true);

        final DataMember number = numberBuilder
                .withMemberType(STORED)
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
                        .withMemberType(MAPPED)
                        .withBinding(number)
                        .build())
                .build();
        namespaceElements.add(TransferEntity1);

        final TransferObjectType TransferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity).build())
                .withRelations(asList(OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName(lowerFirst(TransferEntity1.getName()))
                                .withTarget(TransferEntity1)
                                .withUpper(1)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName() +
                                                "!filter(e | e." + number.getName() + " > 5)")
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true).withName(lowerFirst(TransferEntity1.getName()) + "s")
                                .withTarget(TransferEntity1)
                                .withUpper(-1)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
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
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true).withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withUpper(-1)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true).withName("accessTo" + TransferEntity1.getName())
                                .withTarget(TransferEntity1)
                                .withUpper(-1)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }

    private void mapped2mappedMappedAggregation() {
        final String MODEL_NAME = TEST_TOPIC + "_m2mMappedAggregation";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(String));

        final DataMemberBuilder stringAttrBuilder = DataMemberBuilder.create()
                .withName("stringAttr")
                .withRequired(true)
                .withDataType(String);

        final DataMember stringAttr1 = stringAttrBuilder
                .withMemberType(STORED)
                .build();

        final DataMember stringAttr2 = stringAttrBuilder
                .withMemberType(STORED)
                .build();

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(stringAttr1)
                .build();
        namespaceElements.add(Entity1);

        final EntityType Entity2 = EntityTypeBuilder.create()
                .withName("Entity2")
                .withAttributes(stringAttr2)
                .build();
        namespaceElements.add(Entity2);

        final OneWayRelationMember entity1Composition = OneWayRelationMemberBuilder.create()
                .withLower(0)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withName(lowerFirst(Entity1.getName()))
                .withTarget(Entity1)
                .withUpper(1)
                .withMemberType(STORED)
                .withRelationKind(COMPOSITION)
                .build();

        final OneWayRelationMember entity2Composition = OneWayRelationMemberBuilder.create()
                .withLower(0)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withName(lowerFirst(Entity2.getName()) + "s")
                .withTarget(Entity2)
                .withUpper(-1)
                .withMemberType(STORED)
                .withRelationKind(COMPOSITION)
                .build();

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
                        entity1Composition,
                        entity2Composition
                ))
                .build();
        namespaceElements.add(Entity);

        final TransferObjectType TransferEntity1 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity1.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity1).build())
                .withAttributes(
                        stringAttrBuilder
                                .withMemberType(MAPPED)
                                .withBinding(stringAttr1)
                                .build())
                .build();
        namespaceElements.add(TransferEntity1);

        final TransferObjectType TransferEntity2 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity2.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity2).build())
                .withAttributes(
                        stringAttrBuilder
                                .withMemberType(MAPPED)
                                .withBinding(stringAttr2)
                                .build())
                .build();
        namespaceElements.add(TransferEntity2);

        final TransferObjectType TransferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName(lowerFirst(TransferEntity1.getName()))
                                .withTarget(TransferEntity1)
                                .withBinding(entity1Composition)
                                .withUpper(entity1Composition.getUpper())
                                .withMemberType(MAPPED)
                                .withRelationKind(AGGREGATION)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName(lowerFirst(TransferEntity2.getName()) + "s")
                                .withTarget(TransferEntity2)
                                .withBinding(entity2Composition)
                                .withUpper(entity2Composition.getUpper())
                                .withMemberType(MAPPED)
                                .withRelationKind(AGGREGATION)
                                .build()
                ))
                .build();
        namespaceElements.add(TransferEntity);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName("accessTo" + TransferEntity1.getName())
                                .withTarget(TransferEntity1)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName("accessTo" + TransferEntity2.getName())
                                .withTarget(TransferEntity2)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity2.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }

    private void mapped2mappedDerivedAggregation() {
        final String MODEL_NAME = TEST_TOPIC + "_m2mDerivedAggregation";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        final DataMemberBuilder numberBuilder = DataMemberBuilder.create()
                .withName("number")
                .withDataType(Integer)
                .withRequired(true);

        final DataMember number = numberBuilder
                .withMemberType(STORED)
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
                .withAttributes(
                        numberBuilder
                                .withMemberType(MAPPED)
                                .withBinding(number)
                                .build())
                .build();
        namespaceElements.add(TransferEntity1);

        final TransferObjectType TransferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + Entity.getName())
                .withMapping(MappingBuilder.create().withTarget(Entity).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName(lowerFirst(TransferEntity1.getName()))
                                .withTarget(TransferEntity1)
                                .withUpper(1)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName() +
                                                "!filter(e | e." + number.getName() + " > 5)")
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName(lowerFirst(TransferEntity1.getName()) + "s")
                                .withTarget(TransferEntity1)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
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
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName()
                                )
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withLower(0)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withName("accessTo" + TransferEntity1.getName())
                                .withTarget(TransferEntity1)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName()
                                )
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
