package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.COMPOSITION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.toLowerFirst;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_m2mMappedAggregation implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMappedAggregation")
    public void testCRUDObjectRelationm2mMappedAggregation() {
        // TODO: [1..1] and [1..*] refactor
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

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(stringAttr1)
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final EntityType entityC = EntityTypeBuilder.create()
                .withName("Entity_C")
                .withAttributes(stringAttr2)
                .build();
        entityC.setMapping(MappingBuilder.create().withTarget(entityC).build());
        namespaceElements.add(entityC);

        final OneWayRelationMember entityBComposition = OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(entityB.getName()))
                .withTarget(entityB)
                .withLower(0)
                .withUpper(1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withMemberType(STORED)
                .withRelationKind(COMPOSITION)
                .build();

        final OneWayRelationMember entityCComposition = OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(entityC.getName()) + "s")
                .withTarget(entityC)
                .withLower(0)
                .withUpper(-1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withMemberType(STORED)
                .withRelationKind(COMPOSITION)
                .build();

        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .withRelations(asList(
                        entityBComposition,
                        entityCComposition
                ))
                .build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final TransferObjectType transferEntityB = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityB.getName())
                .withMapping(MappingBuilder.create().withTarget(entityB).build())
                .withAttributes(
                        stringAttrBuilder
                                .withMemberType(MAPPED)
                                .withBinding(stringAttr1)
                                .build())
                .build();
        namespaceElements.add(transferEntityB);

        final TransferObjectType transferEntityC = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityC.getName())
                .withMapping(MappingBuilder.create().withTarget(entityC).build())
                .withAttributes(
                        stringAttrBuilder
                                .withMemberType(MAPPED)
                                .withBinding(stringAttr2)
                                .build())
                .build();
        namespaceElements.add(transferEntityC);

        final TransferObjectType transferEntityA = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityA.getName())
                .withMapping(MappingBuilder.create().withTarget(entityA).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(toLowerFirst(transferEntityB.getName()))
                                .withTarget(transferEntityB)
                                .withBinding(entityBComposition)
                                .withUpper(entityBComposition.getUpper())
                                .withLower(0)
                                .withUpper(1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(MAPPED)
                                .withRelationKind(AGGREGATION)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(toLowerFirst(transferEntityC.getName()) + "s")
                                .withTarget(transferEntityC)
                                .withBinding(entityCComposition)
                                .withUpper(entityCComposition.getUpper())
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
        namespaceElements.add(transferEntityA);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityA.getName())
                                .withTarget(transferEntityA)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityA.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityB.getName())
                                .withTarget(transferEntityB)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityB.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityC.getName())
                                .withTarget(transferEntityC)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityC.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }
}
