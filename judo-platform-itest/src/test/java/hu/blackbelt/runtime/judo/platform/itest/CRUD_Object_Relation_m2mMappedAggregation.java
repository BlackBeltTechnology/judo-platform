package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.lowerFirst;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

public class CRUD_Object_Relation_m2mMappedAggregation implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMappedAggregation")
    public void testCRUDObjectRelationm2mMappedAggregation() {
        final String MODEL_NAME = "CRUD_Object_Relation_m2mMappedAggregation";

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
                .withName(lowerFirst(Entity1.getName()))
                .withTarget(Entity1)
                .withLower(0)
                .withUpper(1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withMemberType(STORED)
                .withRelationKind(COMPOSITION)
                .build();

        final OneWayRelationMember entity2Composition = OneWayRelationMemberBuilder.create()
                .withName(lowerFirst(Entity2.getName()) + "s")
                .withTarget(Entity2)
                .withLower(0)
                .withUpper(-1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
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
                                .withName(lowerFirst(TransferEntity1.getName()))
                                .withTarget(TransferEntity1)
                                .withBinding(entity1Composition)
                                .withUpper(entity1Composition.getUpper())
                                .withLower(0)
                                .withUpper(1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(MAPPED)
                                .withRelationKind(AGGREGATION)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(TransferEntity2.getName()) + "s")
                                .withTarget(TransferEntity2)
                                .withBinding(entity2Composition)
                                .withUpper(entity2Composition.getUpper())
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(MAPPED)
                                .withRelationKind(AGGREGATION)
                                .build()
                ))
                .build();
        namespaceElements.add(TransferEntity);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + TransferEntity1.getName())
                                .withTarget(TransferEntity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + TransferEntity2.getName())
                                .withTarget(TransferEntity2)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity2.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
