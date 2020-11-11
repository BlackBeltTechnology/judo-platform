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
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_QuerySortAndFilter implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_QuerySortAndFilter")
    public void testCRUDObjectQuerySortAndFilter() {
        final String MODEL_NAME = "CRUD_Object_QuerySortAndFilter";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(INTEGER, STRING));

        final EntityType entityA = createEntity("Entity_A")
                .withAttributes(createMandatoryAttribute(STRING_ATTRIBUTE_NAME, STRING))
                .withAttributes(createMandatoryAttribute(INTEGER_ATTRIBUTE_NAME, INTEGER))
                .build();
        namespaceElements.add(entityA);

        final EntityType entityB = createEntity("Entity_B")
                .withAttributes(createMandatoryAttribute(STRING_ATTRIBUTE_NAME, STRING))
                .withAttributes(createMandatoryAttribute(INTEGER_ATTRIBUTE_NAME, INTEGER))
                .build();
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = createMappedTransferObjectWithMappedAttributes(entityB).build();
        namespaceElements.add(transferEntityB);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAccesses(createRelationDefinedAccessTo(asList(entityA, transferEntityB), CREATE))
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
