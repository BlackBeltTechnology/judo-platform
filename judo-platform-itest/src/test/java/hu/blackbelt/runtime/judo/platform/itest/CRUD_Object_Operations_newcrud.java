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
import java.util.Collections;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.IOParameter.INPUT;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.lang.String.format;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Operations_newcrud implements ITest {
    private static final String MODEL_NAME = "CRUD_Object_Operations_newcrud";

    @Test
    @DisplayName("Test CRUD_Object_Operations_newcrud")
    public void testCRUDObjectOperationsnewcrud() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(INTEGER));

        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A").build();
        namespaceElements.add(entityA);
        entityA.getOperations().addAll(asList(
                newCreate(entityA),
                newUpdate(entityA, INSTANCE),
                newDelete(INSTANCE)));

        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B").build();
        namespaceElements.add(entityB);
        entityB.getOperations().addAll(asList(
                newUpdate(entityB, INSTANCE),
                newDelete(INSTANCE)));

        final TransferObjectType transferEntityB = createMappedTransferObjectWithMappedAttributes(entityB).build();
        namespaceElements.add(transferEntityB);
        transferEntityB.getOperations().addAll(asList(
                newCreate(transferEntityB),
                newUpdate(transferEntityB, MAPPED),
                newDelete(MAPPED)));

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAccesses(createRelationDefinedAccessTo(asList(entityA, transferEntityB)))
                .withKind(SYSTEM)
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static Operation newCreate(final TransferObjectType target) {
        final IOParameter ioParameter = createIOParameter(target, 1, 1);
        return OperationBuilder.create()
                .withName("create")
                .withBinding("")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(STATIC)
                .withInput(ioParameter.input)
                .withOutput(ioParameter.output)
                .withBody(format("return new %s::%s(%s.%s)", MODEL_NAME, target.getMapping().getTarget().getName(), INPUT, INTEGER_ATTRIBUTE_NAME))
                .build();
    }

    private static Operation newUpdate(final TransferObjectType target, OperationType operationType) {
        final IOParameter ioParameter = createIOParameter((TransferObjectType) target.getMapping().getTarget(), 1, 1);
        return OperationBuilder.create()
                .withName("update")
                .withBinding(operationType.equals(MAPPED) ? "update" : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withInput(ioParameter.input)
                .withOutput(ioParameter.output)
                .withBody(String.format("" +
                                                "this.%1$s = input.%1$s\n" +
                                                "return this", INTEGER_ATTRIBUTE_NAME))
                .build();
    }

    private static Operation newDelete(OperationType operationType) {
        return OperationBuilder.create()
                .withName("delete")
                .withBinding(operationType.equals(MAPPED) ? "delete" : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .withBody("delete this")
                .build();
    }

}
