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

import static hu.blackbelt.judo.meta.esm.structure.MemberType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_m2mMapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMapped")
    public void testCRUDObjectRelationm2mMapped() {
        final String MODEL_NAME = "CRUD_Object_Relation_m2mMapped";

        ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A").build();
        namespaceElements.add(entityA);
        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B").build();
        namespaceElements.add(entityB);
        final EntityType entityC = createEntityWithIntegerAttribute("Entity_C").build();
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
                        createMappedAssociationTo(storedAssociationToEntityA, transferEntityA),
                        createMappedAssociationTo(storedAssociationToEntityB, transferEntityB),
                        createMappedAssociationTo(storedAssociationToEntityC, transferEntityC)))
                .build();
        namespaceElements.add(transferEntityBase);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(transferEntityBase, CREATE, UPDATE),
                        createRelationDefinedAccessTo(transferEntityA, CREATE),
                        createRelationDefinedAccessTo(transferEntityB, CREATE),
                        createRelationDefinedAccessTo(transferEntityC, CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityBase, entityA, entityB, entityC))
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

    private static OneWayRelationMember createMappedAssociationTo(final OneWayRelationMember binding, final TransferObjectType target) {
        return OneWayRelationMemberBuilder.create()
                .withName("transfer" + binding.getTarget().getName())
                .withTarget(target)
                .withBinding(binding)
                .withLower(binding.getLower())
                .withUpper(binding.getUpper())
                .withMemberType(MAPPED)
                .withRelationKind(ASSOCIATION)
                .withCreateable(binding.isCreateable())
                .withUpdateable(binding.isUpdateable())
                .withDeleteable(binding.isDeleteable())
                .build();
    }

}
