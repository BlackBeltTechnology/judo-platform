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

        final EntityType entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(stringAttr1)
                .build();
        namespaceElements.add(entity1);

        final EntityType entity2 = EntityTypeBuilder.create()
                .withName("Entity2")
                .withAttributes(stringAttr2)
                .build();
        namespaceElements.add(entity2);

        final OneWayRelationMember entity1Composition = OneWayRelationMemberBuilder.create()
                .withName(lowerFirst(entity1.getName()))
                .withTarget(entity1)
                .withLower(0)
                .withUpper(1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withMemberType(STORED)
                .withRelationKind(COMPOSITION)
                .build();

        final OneWayRelationMember entity2Composition = OneWayRelationMemberBuilder.create()
                .withName(lowerFirst(entity2.getName()) + "s")
                .withTarget(entity2)
                .withLower(0)
                .withUpper(-1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withMemberType(STORED)
                .withRelationKind(COMPOSITION)
                .build();

        final EntityType entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
                        entity1Composition,
                        entity2Composition
                ))
                .build();
        namespaceElements.add(entity);

        final TransferObjectType transferEntity1 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity1.getName())
                .withMapping(MappingBuilder.create().withTarget(entity1).build())
                .withAttributes(
                        stringAttrBuilder
                                .withMemberType(MAPPED)
                                .withBinding(stringAttr1)
                                .build())
                .build();
        namespaceElements.add(transferEntity1);

        final TransferObjectType transferEntity2 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity2.getName())
                .withMapping(MappingBuilder.create().withTarget(entity2).build())
                .withAttributes(
                        stringAttrBuilder
                                .withMemberType(MAPPED)
                                .withBinding(stringAttr2)
                                .build())
                .build();
        namespaceElements.add(transferEntity2);

        final TransferObjectType transferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity.getName())
                .withMapping(MappingBuilder.create().withTarget(entity).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(transferEntity1.getName()))
                                .withTarget(transferEntity1)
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
                                .withName(lowerFirst(transferEntity2.getName()) + "s")
                                .withTarget(transferEntity2)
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
        namespaceElements.add(transferEntity);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntity.getName())
                                .withTarget(transferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntity1.getName())
                                .withTarget(transferEntity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity1.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntity2.getName())
                                .withTarget(transferEntity2)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity2.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
