package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.DateType;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.TimestampType;
import hu.blackbelt.judo.meta.esm.type.util.builder.DateTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.TimestampTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RangeType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newDataMemberBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Special_ErrorCodes {
    private static final String MODEL_NAME = "CRUD_Special_ErrorCodes";

    @Test
    @DisplayName("Test CRUD_Special_ErrorCodes")
    public void testErrorCodes() {

        final StringType stringType = StringTypeBuilder.create().withName(STRING_TYPE_NAME).withMaxLength(10).build(); //TODO JNG-4309 Test the min length for a string type
        final StringType emailType = StringTypeBuilder.create().withName("Email").withMaxLength(20).withRegExp("^[A-Za-z0-9\\.\\_\\%\\+\\-]+@[A-Za-z0-9\\.\\-]+\\.[A-Za-z]{2,6}$").build();
        final NumericType doubleType = NumericTypeBuilder.create().withName("Double").withPrecision(10).withScale(2).build();
        final NumericType integerType = NumericTypeBuilder.create().withName(INTEGER_TYPE_NAME).withPrecision(5).withScale(0).build();
        final DateType dateType = DateTypeBuilder.create().withName("Date").build();
        final TimestampType timestampType = TimestampTypeBuilder.create().withName("Timestamp").build();


        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(doubleType, integerType, stringType,emailType,dateType,timestampType));

        final EntityType entityB = createEntity("B")
                .withAttributes(
                        createMandatoryAttribute("doubleAttr", doubleType),
                        createMandatoryAttribute(INTEGER_ATTRIBUTE_NAME, integerType),
                        createMandatoryAttribute(STRING_ATTRIBUTE_NAME, stringType),
                        createNonMandatoryAttribute("emailAttr",emailType),
                        createNonMandatoryAttribute("dateAttr",dateType),
                        createNonMandatoryAttribute("timestampAttr",timestampType)
                )
                .build();
        namespaceElements.add(entityB);

        final IOParameter ioParameter = createIOParameter(entityB, 2, 2);
        final IOParameter ioParameterSingle = createIOParameter(entityB, 1, 1);
        final EntityType entityA = createEntity("A")
                .withRelations(
                            createAggregation(entityB, "bs", 2, 2),
                            createAggregation(entityB, "b", 1, 1),
                            createAggregation(entityB, "bRange", 0, -1))
                .withOperations(
                        createReturnInput(ioParameter, "testOperation"),
                        createReturnInput(ioParameterSingle, "testOperationSingle"))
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

    private static OneWayRelationMember createAggregation(TransferObjectType target, String relationName, int lower, int upper) {
        return OneWayRelationMemberBuilder.create()
                .withName(relationName)
                .withTarget(target)
                .withLower(lower)
                .withUpper(upper)
                .withMemberType(STORED)
                .withRelationKind(AGGREGATION)
                .withTargetDefinedCRUD(false)
                .withRangeType(DERIVED)
                .withRangeExpression(MODEL_NAME + "::" + target.getName() + "!filter(e | e." + INTEGER_ATTRIBUTE_NAME + " > 5)")
                .build();
    }

    private static Operation createReturnInput(IOParameter ioParameter, String operationName) {
        return OperationBuilder.create()
                .withName(operationName)
                .withBinding("")
                .withCustomImplementation(false)
                .withStateful(false)
                .withOperationType(INSTANCE)
                .withInput(ioParameter.input)
                .withOutput(ioParameter.output)
                .withBody("return mutable input\n")
                .build();
    }


}
