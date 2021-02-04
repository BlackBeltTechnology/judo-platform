package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static java.lang.String.format;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Operations_collection {

    private static final String MODEL_NAME = "CRUD_Object_Operations_collection";

    @Test
    @DisplayName("Test CRUD_Object_Operations_collection")
    public void testCRUDObjectOperations() {

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        ///////////////////////////////////////////
        // ENTITY_B ///////////////////////////////
        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B").build();
        namespaceElements.add(entityB);

        ///////////////////////////////////////////
        // ENTITY_A ///////////////////////////////
        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A")
                .withOperations(asList(
                        createIncreaseParamNumber(entityB, INSTANCE),
                        createReturnInput(entityB, INSTANCE)))
                .build();
        namespaceElements.add(entityA);

        ///////////////////////////////////////////
        // ENTITY_D ///////////////////////////////
        final EntityType entityD = createEntityWithIntegerAttribute("Entity_D").build();
        namespaceElements.add(entityD);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_D //////////////////////
        final TransferObjectType transferEntityD = createMappedTransferObjectWithMappedAttributes(entityD).build();
        namespaceElements.add(transferEntityD);

        ///////////////////////////////////////////
        // ENTITY_C ///////////////////////////////
        final Operation entityCIncreaseParamNumber = createIncreaseParamNumber(entityD, INSTANCE);
        final Operation entityCReturnInput = createReturnInput(entityD, INSTANCE);

        final EntityType entityC = createEntityWithIntegerAttribute("Entity_C")
                .withOperations(asList(
                        entityCIncreaseParamNumber,
                        entityCReturnInput))
                .build();
        namespaceElements.add(entityC);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_C //////////////////////
        final TransferObjectType transferEntityC = createMappedTransferObjectWithMappedAttributes(entityC)
                .withOperations(asList(
                        createIncreaseParamNumber(transferEntityD, MAPPED),
                        createReturnInput(transferEntityD, MAPPED)))
                .build();
        namespaceElements.add(transferEntityC);

        ///////////////////////////////////////////
        // ACCESS_POINT ///////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(
                        asList(entityA, entityB, entityD, transferEntityC, transferEntityD), CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(asList(
                        createIncreaseParamNumber(transferEntityD, STATIC),
                        createReturnInput(transferEntityD, STATIC)))
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static Operation createIncreaseParamNumber(final TransferObjectType ioTarget, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        final IOParameter ioParameter = createIOParameter(
                isMapped ? (TransferObjectType) ioTarget.getMapping().getTarget() : ioTarget, 0, -1);
        return OperationBuilder.create()
                .withName("increaseParamNumber")
                .withBinding(isMapped ? "increaseParamNumber" : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ioParameter.input)
                .withBody(format("" +
                                         "var " + MODEL_NAME + "::" + ioTarget.getName() + "[] i = mutable input\n" +
                                         "if(i!any()!isDefined()) {\n" +
                                         "    i!any().%1$s = i!any().%1$s + 1\n" +
                                         "}\n" +
                                         "return i\n", INTEGER_ATTRIBUTE_NAME))
                .withOutput(ioParameter.output)
                .build();
    }

    private static Operation createReturnInput(final TransferObjectType ioTarget, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        final IOParameter ioParameter = createIOParameter(
                isMapped ? (TransferObjectType) ioTarget.getMapping().getTarget() : ioTarget, 0, -1);
        return OperationBuilder.create()
                .withName("returnInput")
                .withBinding(isMapped ? "returnInput" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ioParameter.input)
                .withBody("return mutable input")
                .withOutput(ioParameter.output)
                .build();
    }

}
