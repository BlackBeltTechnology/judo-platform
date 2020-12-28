package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Special_PartialUpdate {

    @Test
    @DisplayName("Test CRUD_Special_PartialUpdate")
    public void testCRUDSpecialPartialUpdate() {
        final String MODEL_NAME = "CRUD_Special_PartialUpdate";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(INTEGER, STRING));

        final EntityType person = newEntityTypeBuilder()
                .withName("Person")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("name")
                                .withDataType(STRING)
                                .withRequired(true)
                                .withMemberType(STORED)
                                .build())
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("yearOfBirth")
                                .withDataType(INTEGER)
                                .withRequired(false)
                                .withMemberType(STORED)
                                .build())
                .build();
        person.setMapping(newMappingBuilder().withTarget(person).build());
        namespaceElements.add(person);

        final EntityType pet = newEntityTypeBuilder()
                .withName("Pet")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("name")
                                .withDataType(STRING)
                                .withRequired(true)
                                .withMemberType(STORED)
                                .build())
                .build();
        pet.setMapping(newMappingBuilder().withTarget(pet).build());
        namespaceElements.add(pet);

        useEntityType(person)
                .withRelations(
                        newOneWayRelationMemberBuilder()
                                .withName("father")
                                .withLower(0)
                                .withUpper(1)
                                .withTarget(person)
                                .withRelationKind(AGGREGATION)
                                .withMemberType(STORED)
                                .build())
                .withRelations(
                        newOneWayRelationMemberBuilder()
                                .withName("pets")
                                .withLower(0)
                                .withUpper(-1)
                                .withTarget(pet)
                                .withRelationKind(AGGREGATION)
                                .withMemberType(STORED)
                                .build())
                .build();

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAccesses(createRelationDefinedAccessTo(asList(person, pet), CREATE, UPDATE, DELETE))
                .withKind(SYSTEM)
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

}
