package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.DELETE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.createAccessTo;

@Slf4j
public class CRUD_Object implements ITest {

    @Test
    @DisplayName("Test CRUD_Object")
    public void testCRUDObject() {
        final String MODEL_NAME = "CRUD_Object";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>();

        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityB.getName())
                .withMapping(MappingBuilder.create().withTarget(entityB).build())
                .build();
        namespaceElements.add(transferEntityB);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        createAccessTo(MODEL_NAME, entityA, CREATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityB, CREATE, DELETE)
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }
}
