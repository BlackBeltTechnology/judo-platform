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
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.lang.String.format;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Operations_single implements ITest {

    private static final String MODEL_NAME = "CRUD_Object_Operations_single";
    private static final String NON_REQUIRED_ATTR_NAME = "non_required";

    @Test
    @DisplayName("Test CRUD_Object_Operations_single")
    public void testCRUDObjectOperations() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));


        ///////////////////////////////////////////
        // ENTITY_B ///////////////////////////////
        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B")
                .withAttributes(DataMemberBuilder.create()
                                        .withName(NON_REQUIRED_ATTR_NAME)
                                        .withDataType(INTEGER)
                                        .withMemberType(STORED)
                                        .withRequired(false)
                                        .build())
                .build();
        namespaceElements.add(entityB);

        ///////////////////////////////////////////
        // ENTITY_A ///////////////////////////////
        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A").build();
        entityA.getOperations().addAll(asList(
                createEmptyAssignmentOperation(INSTANCE, entityB),
                createIncreaseAttribute(INSTANCE),
                createIncreaseParamNumber(entityB, INSTANCE, true),
                createIncreaseParamNumber(entityB, INSTANCE, false),
                createReturnInput(entityB, INSTANCE),
                createReturnInputOptional(entityB, INSTANCE)));
        namespaceElements.add(entityA);

        ///////////////////////////////////////////
        // ENTITY_D ///////////////////////////////
        final EntityType entityD = createEntityWithIntegerAttribute("Entity_D")
                .withAttributes(DataMemberBuilder.create()
                                        .withName(NON_REQUIRED_ATTR_NAME)
                                        .withDataType(INTEGER)
                                        .withMemberType(STORED)
                                        .withRequired(false)
                                        .build())
                .build();
        namespaceElements.add(entityD);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_D //////////////////////
        final TransferObjectType transferEntityD = createMappedTransferObjectWithMappedAttributes(entityD).build();
        namespaceElements.add(transferEntityD);

        ///////////////////////////////////////////
        // ENTITY_C ///////////////////////////////
        final Operation entityCEmptyAssignmentOperation = createEmptyAssignmentOperation(INSTANCE, entityB);
        final Operation entityCIncreaseAttribute = createIncreaseAttribute(INSTANCE);
        final Operation entityCIncreaseParamNumber = createIncreaseParamNumber(entityD, INSTANCE, true);
        final Operation entityCIncreaseNonRequiredParamNumber = createIncreaseParamNumber(entityD, INSTANCE, false);
        final Operation entityCReturnInput = createReturnInput(entityD, INSTANCE);
        final Operation entityCReturnInputOptional = createReturnInputOptional(entityD, INSTANCE);

        final EntityType entityC = createEntityWithIntegerAttribute("Entity_C").build();
        entityC.getOperations().addAll(asList(
                entityCEmptyAssignmentOperation,
                entityCIncreaseAttribute,
                entityCIncreaseParamNumber,
                entityCIncreaseNonRequiredParamNumber,
                entityCReturnInput,
                entityCReturnInputOptional));
        namespaceElements.add(entityC);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_C //////////////////////
        final TransferObjectType transferEntityC = createMappedTransferObjectWithMappedAttributes(entityC).build();
        transferEntityC.getOperations().addAll(asList(
                createEmptyAssignmentOperation(MAPPED, transferEntityD),
                createIncreaseAttribute(MAPPED),
                createIncreaseParamNumber(transferEntityD, MAPPED, true),
                createIncreaseParamNumber(transferEntityD, MAPPED, false),
                createReturnInput(transferEntityD, MAPPED),
                createReturnInputOptional(transferEntityD, MAPPED)));
        namespaceElements.add(transferEntityC);

        ///////////////////////////////////////////
        // ACCESS_POINT ///////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(
                        asList(entityA, entityA, entityB, entityD, transferEntityC, transferEntityD), CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(asList(
                        createDeleteAllOperation(MODEL_NAME, entityA, entityB, entityC, entityD),
                        createEmptyAssignmentOperation(STATIC, transferEntityD),
                        createIncreaseParamNumber(transferEntityD, STATIC, true),
                        createIncreaseParamNumber(transferEntityD, STATIC, false),
                        createReturnInput(transferEntityD, STATIC),
                        createReturnInputOptional(transferEntityD, STATIC)))
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        // TODO enable itest
        build(MODEL_NAME, namespaceElements, log, false);
    }

    private static Operation createEmptyAssignmentOperation(
            final OperationType operationType, final TransferObjectType bodyTarget) {
        return OperationBuilder.create()
                .withName("emptyAssignmentOperation")
                .withBinding(operationType.equals(MAPPED) ? "emptyAssignmentOperation" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withBody(format("var %1$s::%2$s[] e = %1$s::%2$s\n", MODEL_NAME, bodyTarget.getName()))
                .build();
    }

    private static Operation createIncreaseAttribute(final OperationType operationType) {
        return OperationBuilder.create()
                .withName("increaseAttribute")
                .withBinding(operationType.equals(MAPPED) ? "increaseAttribute" : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withBody(format("this.%1$s = this.%1$s + 1", INTEGER_ATTRIBUTE_NAME))
                .build();
    }

    private static Operation createIncreaseParamNumber(
            final TransferObjectType io, final OperationType operationType, boolean isRequired) {
        final boolean isMapped = operationType.equals(MAPPED);
        final IOParameter ioParameter = createIOParameter(
                isMapped ? (TransferObjectType) io.getMapping().getTarget() : io, 1, 1);
        final String operationName = "increase" + (isRequired ? "" : "NonRequired") + "ParamNumber";
        return OperationBuilder.create()
                .withName(operationName)
                .withBinding(isMapped ? operationName : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ioParameter.input)
                .withBody(format("" +
                                         "input.%1$s = input.%1$s + 1\n" +
                                         "\n" +
                                         "return input\n",
                                 isRequired ? INTEGER_ATTRIBUTE_NAME : NON_REQUIRED_ATTR_NAME))
                .withOutput(ioParameter.output)
                .build();
    }

    private static Operation createReturnInput(final TransferObjectType io, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        final IOParameter ioParameter = createIOParameter(
                isMapped ? (TransferObjectType) io.getMapping().getTarget() : io, 1, 1);
        return OperationBuilder.create()
                .withName("returnInput")
                .withBinding(isMapped ? "returnInput" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ioParameter.input)
                .withBody("return input")
                .withOutput(ioParameter.output)
                .build();
    }

    private static Operation createReturnInputOptional(final TransferObjectType io, final OperationType operationType) {
        final boolean isMapped = operationType.equals(MAPPED);
        final IOParameter ioParameter = createIOParameter(
                isMapped ? (TransferObjectType) io.getMapping().getTarget() : io, 0, 1);
        return OperationBuilder.create()
                .withName("returnInputOptional")
                .withBinding(isMapped ? "returnInputOptional" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ioParameter.input)
                .withBody("return input")
                .withOutput(ioParameter.output)
                .build();
    }

}
