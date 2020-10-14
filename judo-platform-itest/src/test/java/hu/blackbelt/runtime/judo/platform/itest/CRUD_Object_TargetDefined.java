package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_TargetDefined implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_TargetDefined")
    public void testCRUDObjectTargetDefined() {
        final String MODEL_NAME = "CRUD_Object_TargetDefined";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        /////////////////////////////////////////
        // ENTITIES /////////////////////////////
        final EntityType entityC = createEntityWithStringAttribute("Entity_C")
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();
        namespaceElements.add(entityC);

        final EntityType entityA = createEntityWithStringAttribute("Entity_A")
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelations(createStoredAssociationTo(entityC))
                .build();
        namespaceElements.add(entityA);

        /////////////////////////////////////////
        // TRANSFER ENTITIES ////////////////////
        final EntityType entityD = createEntityWithStringAttribute("Entity_D")
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();
        namespaceElements.add(entityD);

        final OneWayRelationMember storedAssociationToEntityD = createStoredAssociationTo(entityD);

        final EntityType entityB = createEntityWithStringAttribute("Entity_B")
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelations(storedAssociationToEntityD)
                .build();
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityD = createMappedTransferObjectWithMappedAttributes(entityD)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .build();
        namespaceElements.add(transferEntityD);

        final TransferObjectType transferEntityB = createMappedTransferObjectWithMappedAttributes(entityB)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelations(createMappedRelation(storedAssociationToEntityD, transferEntityD, ASSOCIATION))
                .build();
        namespaceElements.add(transferEntityB);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(
                        createTargetDefinedAccessTo(entityA),
                        createTargetDefinedAccessTo(entityC),
                        createTargetDefinedAccessTo(transferEntityB),
                        createTargetDefinedAccessTo(transferEntityD))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityA, entityB, entityC, entityD))
                .withActorType(actorType)
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static OneWayRelationMember createStoredAssociationTo(final EntityType target) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTargetDefinedCRUD(true)
                .withTarget(target)
                .withRelationKind(ASSOCIATION)
                .withMemberType(STORED)
                .withLower(0)
                .withUpper(-1)
                .build();
    }

}
