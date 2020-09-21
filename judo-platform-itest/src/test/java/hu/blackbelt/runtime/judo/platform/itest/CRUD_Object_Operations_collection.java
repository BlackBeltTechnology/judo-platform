package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Operations_collection implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Operations_collection")
    public void testCRUDObjectOperations() {
        // IN PROGRESS TODO full refactor
        final String MODEL_NAME = "CRUD_Object_Operations_collection";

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
        final TransferObjectType transferEntityD = createMappedTransferObjectWithMappedAttribute(entityD,
                entityD.getAttributes().stream()
                        .findFirst().orElseThrow(() -> new RuntimeException("Attribute cannot be found"))
                        .getMember())
                .build();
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
        final TransferObjectType transferEntityC = createMappedTransferObjectWithMappedAttribute(entityC,
                entityC.getAttributes().stream().findFirst()
                        .orElseThrow(() -> new RuntimeException("Attribute cannot be found"))
                        .getMember())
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
                .withAccesses(
                        createRelationDefinedAccessTo(entityA, CREATE),
                        createRelationDefinedAccessTo(entityB, CREATE),
                        createRelationDefinedAccessTo(transferEntityC, CREATE),
                        createRelationDefinedAccessTo(transferEntityD, CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(asList(
                        createDeleteAllOperation(MODEL_NAME, entityA, entityB, entityC, entityD),
                        createIncreaseParamNumber(transferEntityD, STATIC),
                        createReturnInput(transferEntityD, STATIC)))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, entityA, CREATE),
                        createAccessTo(MODEL_NAME, entityB, CREATE),
                        createAccessTo(MODEL_NAME, transferEntityC, CREATE),
                        createAccessTo(MODEL_NAME, transferEntityD, CREATE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static Operation createIncreaseParamNumber(final TransferObjectType ioTarget, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        return OperationBuilder.create()
                .withName("increaseParamNumber")
                .withBinding(isMapped ? "increaseParamNumber" : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(isMapped ? ioTarget.getMapping().getTarget() : ioTarget)
                        .withLower(0)
                        .withUpper(-1)
                        .build())
                .withBody("" +
                        "if(input!any()!isDefined()) {\n" +
                        "    input!any().integerAttr = input!any().integerAttr + 1\n" +
                        "    return input\n" +
                        "}\n")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(isMapped ? ioTarget.getMapping().getTarget() : ioTarget)
                        .withLower(0)
                        .withUpper(-1)
                        .build())
                .build();
    }

    private static Operation createReturnInput(final TransferObjectType ioTarget, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        return OperationBuilder.create()
                .withName("returnInput")
                .withBinding(isMapped ? "returnInput" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(isMapped ? ioTarget.getMapping().getTarget() : ioTarget)
                        .withLower(0)
                        .withUpper(-1)
                        .build())
                .withBody("return input")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(isMapped ? ioTarget.getMapping().getTarget() : ioTarget)
                        .withLower(0)
                        .withUpper(-1)
                        .build())
                .build();
    }

}
