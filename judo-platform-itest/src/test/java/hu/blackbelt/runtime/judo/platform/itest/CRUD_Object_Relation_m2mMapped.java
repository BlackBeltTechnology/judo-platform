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
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

public class CRUD_Object_Relation_m2mMapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMapped")
    public void testCRUDObjectRelationm2mMapped() {
        final String MODEL_NAME = "CRUD_Object_Relation_m2mMapped";

        ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        final DataMember number = DataMemberBuilder.create()
                .withName("number")
                .withDataType(Integer)
                .withMemberType(STORED)
                .build();

        final EntityType entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(number)
                .build();
        namespaceElements.add(entity1);

        final OneWayRelationMember storedAssociation = OneWayRelationMemberBuilder.create()
                .withName("storedAssociation")
                .withTarget(entity1)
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
                .withTarget(entity1)
                .withLower(0)
                .withUpper(-1)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();

        final EntityType entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
                        storedAssociation,
                        storedAssociations
                ))
                .build();
        namespaceElements.add(entity);

        final TransferObjectType transferEntity1 = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity1.getName())
                .withMapping(MappingBuilder.create().withTarget(entity1).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withDataType(Integer)
                        .withBinding(number)
                        .withMemberType(MAPPED)
                        .build())
                .build();
        namespaceElements.add(transferEntity1);

        final TransferObjectType transferEntity = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entity.getName())
                .withMapping(MappingBuilder.create().withTarget(entity).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("mappedAssociation")
                                .withTarget(transferEntity1)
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
                                .withTarget(transferEntity1)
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
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntity1.getName())
                                .withTarget(transferEntity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withRelationKind(ASSOCIATION)
                                .withMemberType(DERIVED)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity1.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
