package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;

@Slf4j
public class CRUD_Object_MappingFilter implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_MappingFilter")
    public void testCRUDObjectMappingFilter() {
        final String MODEL_NAME = "CRUD_Object_MappingFilter";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(INTEGER));

        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A").build();
        namespaceElements.add(entityA);

        final TransferObjectType transferEntityA = createMappedTransferObjectWithMappedAttributes(entityA)
                .withMapping(MappingBuilder.create()
                        .withTarget(entityA)
                        .withFilter("self." + INTEGER_ATTRIBUTE_NAME + " > 5")
                        .build())
                .build();
        namespaceElements.add(transferEntityA);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(
                        createRelationDefinedAccessTo(entityA, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityA, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityA))
                .withActorType(actorType)
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }


}
