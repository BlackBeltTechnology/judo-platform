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
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.camelCase;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_m2mDerivedAggregation implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mDerivedAggregation")
    public void testCRUDObjectRelationm2mDerivedAggregation() {
        final String MODEL_NAME = "CRUD_Object_Relation_m2mDerivedAggregation";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        final DataMember number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build();

        final EntityType entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(number)
                .build();
        entity1.setMapping(MappingBuilder.create().withTarget(entity1).build());
        namespaceElements.add(entity1);

        final EntityType entity = EntityTypeBuilder.create()
                .withName("Entity")
                .build();
        entity.setMapping(MappingBuilder.create().withTarget(entity).build());
        namespaceElements.add(entity);

        final TransferObjectType transferEntity1 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity1.getName())
                .withMapping(MappingBuilder.create().withTarget(entity1).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(MAPPED)
                        .withBinding(number)
                        .withDataType(Integer)
                        .build())
                .build();
        namespaceElements.add(transferEntity1);

        final TransferObjectType transferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity.getName())
                .withMapping(MappingBuilder.create().withTarget(entity).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(camelCase(transferEntity1.getName()))
                                .withTarget(transferEntity1)
                                .withLower(0)
                                .withUpper(1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity1.getMapping().getTarget().getName() +
                                                "!filter(e | e.number > 5)!any()")
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(camelCase(transferEntity1.getName()) + "s")
                                .withTarget(transferEntity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity1.getMapping().getTarget().getName() +
                                                "!filter(e | e.number > 5)")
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
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }
}
