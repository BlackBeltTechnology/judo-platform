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
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.ABSTRACT;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.lang.String.format;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Inheritance_abstract implements ITest {

    private static final String MODEL_NAME = "CRUD_Object_Inheritance_abstract";

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_abstract")
    public void testCRUDObjectInheritanceAbstract() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        /////////////////////////////////////////
        // ENTITY_C /////////////////////////////
        final EntityType entityC = createEntity("Entity_C").build();
        namespaceElements.add(entityC);

        /////////////////////////////////////////
        // ENTITY_A /////////////////////////////
        final EntityType entityA = createEntity("Entity_A")
                .withAbstract_(true)
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("absStoredAttr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("absDerivedAttr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.absStoredAttr")
                                .build()))
                .withRelations(OneWayRelationMemberBuilder.create()
                                       .withName(toLowerFirst(entityC.getName()))
                                       .withTarget(entityC)
                                       .withLower(0)
                                       .withUpper(-1)
                                       .withCreateable(true)
                                       .withMemberType(STORED)
                                       .withRelationKind(ASSOCIATION)
                                       .build())
                .withOperations(asList(
                        createAbsOperation(null, ABSTRACT),
                        createAbsReturnInput(entityC, ABSTRACT)))
                .build();
        namespaceElements.add(entityA);

        /////////////////////////////////////////
        // ENTITY_B /////////////////////////////
        final EntityType entityB = createEntity("Entity_B", entityA)
                .withOperations(asList(
                        createAbsOperation(entityC, INSTANCE),
                        createAbsReturnInput(entityC, INSTANCE)))
                .build();
        namespaceElements.add(entityB);

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(
                        createRelationDefinedAccessTo(entityA),
                        createRelationDefinedAccessTo(entityB, CREATE, UPDATE),
                        createRelationDefinedAccessTo(entityC, CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityC, entityB, entityA))
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        // TODO enable itest
        build(MODEL_NAME, namespaceElements, log, false);
    }

    private static Operation createAbsOperation(final EntityType target, final OperationType operationType) {
        final boolean isInstance = operationType.equals(INSTANCE);
        final Operation operation = OperationBuilder.create()
                .withName("absOperation")
                .withBinding(isInstance ? "absOperation" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withBody("")
                .withOperationType(operationType)
                .build();
        if(isInstance) operation.setBody(format("var %1$s::%2$s[] c = %1$s::%2$s", MODEL_NAME, target.getName()));
        return operation;
    }

    private static Operation createAbsReturnInput(final EntityType target, final OperationType operationType) {
        final boolean isInstance = operationType.equals(INSTANCE);
        final IOParameter ioParameter = createIOParameter(target, 1, 1);
        final Operation operation = OperationBuilder.create()
                .withName("absReturnInput")
                .withBinding(isInstance ? "absReturnInput" : "")
                .withOperationType(operationType)
                .withInput(ioParameter.input)
                .withOutput(ioParameter.output)
                .build();
        if(isInstance) operation.setBody("return input");
        return operation;
    }

}
