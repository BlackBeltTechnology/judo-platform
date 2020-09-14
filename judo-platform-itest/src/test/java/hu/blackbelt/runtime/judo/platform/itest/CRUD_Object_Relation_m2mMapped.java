package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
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

import static hu.blackbelt.judo.meta.esm.structure.MemberType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_m2mMapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMapped")
    public void testCRUDObjectRelationm2mMapped() {
        // TODO refactor with [1..1] relation
        final String MODEL_NAME = "CRUD_Object_Relation_m2mMapped";

        ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        final DataMember number = DataMemberBuilder.create()
                .withName("number")
                .withDataType(INTEGER)
                .withMemberType(STORED)
                .build();

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(number)
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final OneWayRelationMember storedAssociation = OneWayRelationMemberBuilder.create()
                .withName("storedAssociation")
                .withTarget(entityB)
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
                .withTarget(entityB)
                .withLower(0)
                .withUpper(-1)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();

        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .withRelations(asList(
                        storedAssociation,
                        storedAssociations))
                .build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final TransferObjectType transferEntityB = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityB.getName())
                .withMapping(MappingBuilder.create().withTarget(entityB).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withDataType(INTEGER)
                        .withBinding(number)
                        .withMemberType(MAPPED)
                        .build())
                .build();
        namespaceElements.add(transferEntityB);

        final TransferObjectType transferEntityA = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityA.getName())
                .withMapping(MappingBuilder.create().withTarget(entityA).build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("mappedAssociation")
                                .withTarget(transferEntityB)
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
                                .withTarget(transferEntityB)
                                .withBinding(storedAssociations)
                                .withLower(0)
                                .withUpper(-1)
                                .withMemberType(MAPPED)
                                .withRelationKind(ASSOCIATION)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build()))
                .build();
        namespaceElements.add(transferEntityA);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(transferEntityA, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityB, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, transferEntityA, CREATE, UPDATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityB, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }
}
