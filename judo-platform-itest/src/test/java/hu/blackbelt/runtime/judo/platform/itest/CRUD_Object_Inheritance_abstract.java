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
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.ABSTRACT;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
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
        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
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
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        /////////////////////////////////////////
        // ENTITY_B /////////////////////////////
        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withGeneralizations(GeneralizationBuilder.create().withTarget(entityA).build())
                .withOperations(asList(
                        createAbsOperation(entityC, INSTANCE),
                        createAbsReturnInput(entityC, INSTANCE)))
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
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
                .withRelations(
                        createAccessTo(MODEL_NAME, entityA),
                        createAccessTo(MODEL_NAME, entityB, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityC, CREATE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static Operation createAbsOperation(final EntityType target, final OperationType operationType) {
        final boolean isInstance = operationType.equals(INSTANCE);
        final Operation operation = OperationBuilder.create()
                .withName("absOperation")
                .withBinding(isInstance ? "absOperation" : "")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(operationType)
                .build();
        if(isInstance) operation.setBody("" +
                "var " + MODEL_NAME + "::" + target.getName() + "[] c = " +
                "" + MODEL_NAME + "::" + target.getName());
        return operation;
    }

    private static Operation createAbsReturnInput(final EntityType target, final OperationType operationType) {
        final boolean isInstance = operationType.equals(INSTANCE);
        final Operation operation = OperationBuilder.create()
                .withName("absReturnInput")
                .withBinding(isInstance ? "absReturnInput" : "")
                .withOperationType(operationType)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(target)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(target)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .build();
        if(isInstance) operation.setBody("return input");
        return operation;
    }

}
