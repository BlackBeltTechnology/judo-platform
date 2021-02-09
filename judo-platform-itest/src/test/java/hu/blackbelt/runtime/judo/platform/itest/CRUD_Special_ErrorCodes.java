package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Special_ErrorCodes {
    @Test
    @DisplayName("Test CRUD_Special_ErrorCodes")
    public void testErrorCodes() {
        final String MODEL_NAME = "CRUD_Special_ErrorCodes";

        final StringType stringType = StringTypeBuilder.create().withName(STRING_TYPE_NAME).withMaxLength(10).build();
        final NumericType doubleType = NumericTypeBuilder.create().withName("Double").withPrecision(10).withScale(2).build();
        final NumericType integerType = NumericTypeBuilder.create().withName(INTEGER_TYPE_NAME).withPrecision(5).withScale(0).build();

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(doubleType, integerType, stringType));

        final EntityType entityB = createEntity("B")
                .withAttributes(
                        createMandatoryAttribute("doubleAttr", doubleType),
                        createMandatoryAttribute(INTEGER_ATTRIBUTE_NAME, integerType),
                        createMandatoryAttribute(STRING_ATTRIBUTE_NAME, stringType))
                .build();
        namespaceElements.add(entityB);

        final IOParameter ioParameter = createIOParameter(entityB, 2, 2);
        final IOParameter ioParameterSingle = createIOParameter(entityB, 1, 1);
        final EntityType entityA = createEntity("A")
                .withRelations(
                        OneWayRelationMemberBuilder.create()
                                .withName("bs")
                                .withTarget(entityB)
                                .withLower(2)
                                .withUpper(2)
                                .withMemberType(STORED)
                                .withRelationKind(AGGREGATION)
                                .withTargetDefinedCRUD(false)
                                .withCreateable(true)
                                .withDeleteable(true)
                                .withUpdateable(true)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("b")
                                .withTarget(entityB)
                                .withLower(1)
                                .withUpper(1)
                                .withMemberType(STORED)
                                .withRelationKind(AGGREGATION)
                                .withTargetDefinedCRUD(false)
                                .withCreateable(true)
                                .withDeleteable(true)
                                .withUpdateable(true)
                                .build())
                .withOperations(
                        OperationBuilder.create()
                                .withName("testOperation")
                                .withBinding("")
                                .withCustomImplementation(false)
                                .withStateful(false)
                                .withOperationType(INSTANCE)
                                .withInput(ioParameter.input)
                                .withOutput(ioParameter.output)
                                .withBody("return mutable input\n")
                                .build(),
                        OperationBuilder.create()
                                .withName("testOperationSingle")
                                .withBinding("")
                                .withCustomImplementation(false)
                                .withStateful(false)
                                .withOperationType(INSTANCE)
                                .withInput(ioParameterSingle.input)
                                .withOutput(ioParameterSingle.output)
                                .withBody("return mutable input\n")
                                .build())
                .build();
        namespaceElements.add(entityA);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAccesses(createRelationDefinedAccessTo(asList(entityA, entityB), CREATE, UPDATE, DELETE))
                .withKind(SYSTEM)
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        final ActorType actorType2 = ActorTypeBuilder.create()
                .withName(ACTOR + "2")
                .withAccesses(createRelationDefinedAccessTo(entityB))
                .withKind(SYSTEM)
                .build();
        namespaceElements.add(actorType2);

        final TransferObjectType accessPoint2 = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT + "2")
                .withActorType(actorType2)
                .build();
        namespaceElements.add(accessPoint2);

        build(MODEL_NAME, namespaceElements, log);
    }

}
