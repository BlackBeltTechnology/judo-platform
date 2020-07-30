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

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(number)
                .build();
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

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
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
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName())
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
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity1.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
