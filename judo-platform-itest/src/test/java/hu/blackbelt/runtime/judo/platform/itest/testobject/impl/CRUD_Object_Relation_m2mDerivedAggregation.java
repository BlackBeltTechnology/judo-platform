package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject.build;
import static hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject.lowerFirst;
import static java.util.Arrays.asList;

public class CRUD_Object_Relation_m2mDerivedAggregation implements TestObject {
    @Override
    public void buildEsmModel() {
        final String MODEL_NAME = "CRUD_Object_Relation_m2mDerivedAggregation";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(Integer));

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
                                .withName(lowerFirst(TransferEntity1.getName()))
                                .withTarget(TransferEntity1)
                                .withLower(0)
                                .withUpper(1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName() +
                                                "!filter(e | e." + number.getName() + " > 5)")
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(TransferEntity1.getName()) + "s")
                                .withTarget(TransferEntity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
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
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity.getName())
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
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity1.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
