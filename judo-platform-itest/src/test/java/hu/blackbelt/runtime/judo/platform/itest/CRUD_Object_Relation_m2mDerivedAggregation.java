package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.toLowerFirst;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_m2mDerivedAggregation implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mDerivedAggregation")
    public void testCRUDObjectRelationm2mDerivedAggregation() {
        // TODO: [1..1] and [1..*] refactor
        final String MODEL_NAME = "CRUD_Object_Relation_m2mDerivedAggregation";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        final DataMember number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build();

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(number)
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final TransferObjectType transferEntityB = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityB.getName())
                .withMapping(MappingBuilder.create().withTarget(entityB).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(MAPPED)
                        .withBinding(number)
                        .withDataType(Integer)
                        .build())
                .build();
        namespaceElements.add(transferEntityB);

        final TransferObjectType transferEntityA = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityA.getName())
                .withMapping(MappingBuilder.create().withTarget(entityA).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(toLowerFirst(transferEntityB.getName()))
                                .withTarget(transferEntityB)
                                .withLower(0)
                                .withUpper(1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityB.getMapping().getTarget().getName() +
                                                "!filter(e | e.number > 5)!any()")
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(toLowerFirst(transferEntityB.getName()) + "s")
                                .withTarget(transferEntityB)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityB.getMapping().getTarget().getName() +
                                                "!filter(e | e.number > 5)")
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
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }
}
