package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.*;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static java.lang.String.format;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Operations_Registration {

    private static final String MODEL_NAME = "CRUD_Object_Operations_Registration"; //isnt this maybe the SimpleOrderManagement?
    private static final String NON_REQUIRED_ATTR_NAME = "required"; //non_required to required i think bc its obligatory to fill the boxes. We even need this one?

    @Test
    @DisplayName("Test CRUD_Object_Operations_Registration")
    public void testCRUDObjectOperations() {

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING)); //string? isnt this the type of the parameters we need?

        //EntityA
        final EntityType entityA = createEntity("EntityA")
                .withAttributes(DataMemberBuilder.create()
                        .withName(STRING_ATTR_NAME)     //withName - what this means?
                        .withDataType(STRING)
                        .withMemberType(STORED)     //meaning this? stored in db maybe?
                        .withRequired(true)         //i guess this is condition that we must give parameters to the test in simpleOrderManagement
                        .build())
                .build();
        namespaceElements.add(entityA);

        final TransferObjectType EntityATO = createMappedTransferObjectWithMappedAttributes(entityA).build(); //i think i'll need this one bc i need to map 2 enitites (i mean about the createMapped thing)
        namespaceElements.add(EntityATO);

        //EntityB
        final EntityType entityB = createEntity("EntityB")
                .withAttributes(DataMemberBuilder.create()
                        .withName(STRING_ATTR_NAME)
                        .withDataType(STRING)
                        .withMemberType(STORED)
                        .withRequired(true)
                        .build())
                .build();
        namespaceElements.add(entityB);

        final TransferObjectType EntityBTO = createMappedTransferObjectWithMappedAttributes(entityB).build(); //i think i'll need this one bc i need to map 2 enitites (i mean about the createMapped thing)
        namespaceElements.add(EntityBTO);

        /*

        final Operation entityCEmptyAssignmentOperation = createEmptyAssignmentOperation(INSTANCE, entityB);    //operation

        planetTO.getRelations().add(                //planetTO aggregation with creatures
                OneWayRelationMemberBuilder.create().withName("creatures")
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withRelationKind(RelationKind.AGGREGATION)         //aggregation
                        .withMemberType(MemberType.MAPPED)
                        .withBinding(planet.getRelations().get(0))
                        .withTarget(creatureTO)
                        .withTargetDefinedCRUD(false)
                        .build()
        );

         */

    }
}
