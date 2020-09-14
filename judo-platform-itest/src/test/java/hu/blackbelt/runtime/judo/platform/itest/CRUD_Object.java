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

import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.DELETE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;

@Slf4j
public class CRUD_Object implements ITest {

    @Test
    @DisplayName("Test CRUD_Object")
    public void testCRUDObject() {
        final String MODEL_NAME = "CRUD_Object";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>();

        final EntityType entityA = createEntity("Entity_A").build();
        namespaceElements.add(entityA);

        final EntityType entityB = createEntity("Entity_B").build();
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = createMappedTransferObject(entityB).build();
        namespaceElements.add(transferEntityB);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(entityA, CREATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityB, CREATE, DELETE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .withAttributes()
                .withRelations(
                        createAccessTo(MODEL_NAME, entityA, CREATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityB, CREATE, DELETE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

}
