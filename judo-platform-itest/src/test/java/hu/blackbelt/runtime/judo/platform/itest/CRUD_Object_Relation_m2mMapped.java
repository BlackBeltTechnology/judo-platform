package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.StringType;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders.newStringTypeBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Relation_m2mMapped {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMapped")
    public void testCRUDObjectRelationm2mMapped() {
        final String MODEL_NAME = "CRUD_Object_Relation_m2mMapped";

        StringType stringShort = newStringTypeBuilder().withName("StringShort").withMaxLength(5).build();
        ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(List.of(STRING, stringShort));

        final EntityType entityA = createEntityWithStringAttribute("Entity_A")
                .withAttributes(createNonMandatoryAttribute("str", stringShort))
                .build();
        namespaceElements.add(entityA);
        final EntityType entityB = createEntityWithStringAttribute("Entity_B")
                .withAttributes(createNonMandatoryAttribute("str", stringShort))
                .build();
        namespaceElements.add(entityB);
        final EntityType entityC = createEntityWithStringAttribute("Entity_C")
                .withAttributes(createNonMandatoryAttribute("str", stringShort))
                .build();
        namespaceElements.add(entityC);

        final OneWayRelationMember storedAssociationToEntityA = createStoredAssociationTo(entityA, 0, 1);
        final OneWayRelationMember storedAssociationToEntityB = createStoredAssociationTo(entityB, 1, 1);
        final OneWayRelationMember storedAssociationToEntityC = createStoredAssociationTo(entityC, 0, -1);

        final EntityType entityBase = createEntity("Entity_Base")
                .withRelations(asList(
                        storedAssociationToEntityA,
                        storedAssociationToEntityB,
                        storedAssociationToEntityC))
                .build();
        namespaceElements.add(entityBase);

        final TransferObjectType transferEntityA = createMappedTransferObjectWithMappedAttributes(entityA).build();
        namespaceElements.add(transferEntityA);
        final TransferObjectType transferEntityB = createMappedTransferObjectWithMappedAttributes(entityB).build();
        namespaceElements.add(transferEntityB);
        final TransferObjectType transferEntityC = createMappedTransferObjectWithMappedAttributes(entityC).build();
        namespaceElements.add(transferEntityC);

        final TransferObjectType transferEntityBase = createMappedTransferObject(entityBase)
                .withRelations(asList(
                        createMappedRelation(storedAssociationToEntityA, transferEntityA, ASSOCIATION),
                        createMappedRelation(storedAssociationToEntityB, transferEntityB, ASSOCIATION),
                        createMappedRelation(storedAssociationToEntityC, transferEntityC, ASSOCIATION)))
                .build();
        namespaceElements.add(transferEntityBase);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(transferEntityBase, CREATE, UPDATE))
                .withAccesses(createRelationDefinedAccessTo(asList(transferEntityA, transferEntityB, transferEntityC), CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static OneWayRelationMember createStoredAssociationTo(final TransferObjectType ioTarget, int lower, int upper) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(ioTarget.getName()))
                .withTarget(ioTarget)
                .withLower(lower)
                .withUpper(upper)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();
    }

}
