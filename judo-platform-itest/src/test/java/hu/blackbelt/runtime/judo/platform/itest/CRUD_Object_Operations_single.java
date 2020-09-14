package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.Class;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Operations_single implements ITest {

    private static final String MODEL_NAME = "CRUD_Object_Operations_single";

    @Test
    @DisplayName("Test CRUD_Object_Operations_single")
    public void testCRUDObjectOperations() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        ///////////////////////////////////////////
        // ENTITY_B ///////////////////////////////
        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B").build();
        namespaceElements.add(entityB);

        ///////////////////////////////////////////
        // ENTITY_A ///////////////////////////////
        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A").build();
        entityA.getOperations().addAll(asList(
                createEmptyAssignmentOperation(INSTANCE, entityB),
                createIncreaseAttribute(INSTANCE),
                createIncreaseParamNumber(entityB, INSTANCE),
                createReturnInput(entityB, INSTANCE),
                createReturnInputOptional(entityB, INSTANCE)));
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
                        .getMember()).build();
        namespaceElements.add(transferEntityD);

        ///////////////////////////////////////////
        // ENTITY_C ///////////////////////////////
        final Operation entityCEmptyAssignmentOperation = createEmptyAssignmentOperation(INSTANCE, entityB);
        final Operation entityCIncreaseAttribute = createIncreaseAttribute(INSTANCE);
        final Operation entityCIncreaseParamNumber = createIncreaseParamNumber(entityD, INSTANCE);
        final Operation entityCReturnInput = createReturnInput(entityD, INSTANCE);
        final Operation entityCReturnInputOptional = createReturnInputOptional(entityD, INSTANCE);

        final EntityType entityC = createEntityWithIntegerAttribute("Entity_C").build();
        entityC.getOperations().addAll(asList(
                entityCEmptyAssignmentOperation,
                entityCIncreaseAttribute,
                entityCIncreaseParamNumber,
                entityCReturnInput,
                entityCReturnInputOptional));
        namespaceElements.add(entityC);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_C //////////////////////
        final TransferObjectType transferEntityC = createMappedTransferObjectWithMappedAttribute(entityC,
                entityC.getAttributes().stream()
                        .findFirst().orElseThrow(() -> new RuntimeException("Attribute cannot be found"))
                        .getMember()).build();
        transferEntityC.getOperations().addAll(asList(
                createEmptyAssignmentOperation(MAPPED, transferEntityD),
                createIncreaseAttribute(MAPPED),
                createIncreaseParamNumber(transferEntityD, MAPPED),
                createReturnInput(transferEntityD, MAPPED),
                createReturnInputOptional(transferEntityD, MAPPED)));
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
                        createEmptyAssignmentOperation(STATIC, transferEntityD),
                        createIncreaseParamNumber(transferEntityD, STATIC),
                        createReturnInput(transferEntityD, STATIC),
                        createReturnInputOptional(transferEntityD, STATIC)))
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

    private static Operation createEmptyAssignmentOperation(
            final OperationType operationType, final TransferObjectType bodyTarget) {
        return OperationBuilder.create()
                .withName("emptyAssignmentOperation")
                .withBinding(operationType.equals(MAPPED) ? "emptyAssignmentOperation" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withBody("var " + MODEL_NAME + "::" + bodyTarget.getName() + "[] e = " +
                        MODEL_NAME + "::" + bodyTarget.getName() + "\n")
                .build();
    }

    private static Operation createIncreaseAttribute(final OperationType operationType) {
        return OperationBuilder.create()
                .withName("increaseAttribute")
                .withBinding(operationType.equals(MAPPED) ? "increaseAttribute" : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withBody("this.integerAttr = this.integerAttr + 1")
                .build();
    }

    private static Operation createIncreaseParamNumber(
            final TransferObjectType io, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        final Class ioTarget = isMapped ? io.getMapping().getTarget() : io;
        return OperationBuilder.create()
                .withName("increaseParamNumber")
                .withBinding(isMapped ? "increaseParamNumber" : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(ioTarget)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .withBody("" +
                        "input.integerAttr = input.integerAttr + 1\n" +
                        "\n" +
                        "return input\n")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(ioTarget)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .build();
    }

    private static Operation createReturnInput(final TransferObjectType io, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        final Class ioTarget = isMapped ? io.getMapping().getTarget() : io;
        return OperationBuilder.create()
                .withName("returnInput")
                .withBinding(isMapped ? "returnInput" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(ioTarget)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .withBody("return input")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(ioTarget)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .build();
    }

    private static Operation createReturnInputOptional(final TransferObjectType io, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        final Class ioTarget = isMapped ? io.getMapping().getTarget() : io;
        return OperationBuilder.create()
                .withName("returnInputOptional")
                .withBinding(isMapped ? "returnInputOptional" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(ioTarget)
                        .withLower(0)
                        .withUpper(1)
                        .build())
                .withBody("return input")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(ioTarget)
                        .withLower(0)
                        .withUpper(1)
                        .build())
                .build();
    }

}
