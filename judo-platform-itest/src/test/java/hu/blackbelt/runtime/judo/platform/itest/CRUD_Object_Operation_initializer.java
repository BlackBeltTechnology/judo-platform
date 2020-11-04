package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.lang.String.format;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

/**
 * This test's only purpose is to test if initializer script runs at start and it is successful
 */
@Slf4j
public class CRUD_Object_Operation_initializer implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Operation_initializer")
    public void testCRUDObjectOperationinitializer() {
        final String MODEL_NAME = "CRUD_Object_Operation_initializer";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A").build();
        namespaceElements.add(entityA);

        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B").build();
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = createMappedTransferObjectWithMappedAttributes(entityB).build();
        namespaceElements.add(transferEntityB);

        final EntityType entityInit = createEntity("Entity_Init")
                .withAbstract_(true)
                .withOperations(
                        OperationBuilder.create()
                                .withName("init")
                                .withBinding("")
                                .withStateful(true)
                                .withInitializer(true)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withBody(format(
                                        "" +
                                                "var %1$s::%2$s ea1 = new %1$s::%2$s(%4$s = 15)\n" +
                                                "var %1$s::%2$s ea2 = new %1$s::%2$s(%4$s = 20)\n" +
                                                "var %1$s::%3$s teb1 = new %1$s::%3$s(%4$s = 25)\n" +
                                                "var %1$s::%3$s teb2 = new %1$s::%3$s(%4$s = 30)\n",
                                        MODEL_NAME, entityA.getName(), transferEntityB.getName(), INTEGER_ATTRIBUTE_NAME))
                                .build())
                .build();
        namespaceElements.add(entityInit);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAccesses(createRelationDefinedAccessTo(asList(entityA, transferEntityB)))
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
