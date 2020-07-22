package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject.build;
import static java.util.Arrays.asList;

public class CRUD_Object_Relation_e2eDerived implements TestObject {
    @Override
    public void buildEsmModel() {
        final String MODEL_NAME = "CRUD_Object_Relation_e2eDerived";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(Integer));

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
                                .withGetterExpression(
                                        MODEL_NAME + "::" + entityType1.getName() + "!filter(e | e.number > 5)")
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
                                .withGetterExpression(
                                        MODEL_NAME + "::" + entityType1.getName() + "!filter(e | e.number > 5)")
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
}
