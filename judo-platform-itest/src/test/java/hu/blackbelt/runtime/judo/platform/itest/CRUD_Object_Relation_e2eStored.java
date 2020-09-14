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

import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_e2eStored implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_e2eStored")
    public void testCRUDObjectRelatione2eStored() {
        final String MODEL_NAME = "CRUD_Object_Relation_e2eStored";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        final EntityType entityA = createEntityWithStringAttribute("Entity_A").build();
        namespaceElements.add(entityA);

        final EntityType entityB = createEntityWithStringAttribute("Entity_B").build();
        namespaceElements.add(entityB);

        final EntityType entityC = createEntityWithStringAttribute("Entity_C").build();
        namespaceElements.add(entityC);

        final EntityType entityBase = createEntity("Entity_Base")
                .withRelations(asList(
                        createStoredAssociationTo(entityA, 0, 1),
                        createStoredAssociationTo(entityB, 1, 1),
                        createStoredAssociationTo(entityC, 0, -1)))
                .build();
        namespaceElements.add(entityBase);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(entityBase, CREATE, UPDATE),
                        createRelationDefinedAccessTo(entityA, CREATE),
                        createRelationDefinedAccessTo(entityB, CREATE),
                        createRelationDefinedAccessTo(entityC, CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityA, entityC, entityBase, entityB))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, entityBase, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityA, CREATE),
                        createAccessTo(MODEL_NAME, entityB, CREATE),
                        createAccessTo(MODEL_NAME, entityC, CREATE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static OneWayRelationMember createStoredAssociationTo(final EntityType target, int lower, int upper) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withLower(lower)
                .withUpper(upper)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelationKind(ASSOCIATION)
                .withMemberType(STORED)
                .build();
    }

}
