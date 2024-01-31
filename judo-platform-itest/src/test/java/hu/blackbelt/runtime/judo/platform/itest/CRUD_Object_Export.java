package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorKind;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.EnumerationMember;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.TimestampType;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.TimestampTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.*;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newDataMemberBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Export {

    private static String ENUM_TYPE_NAME = "EnumType";
    private static String TIMESTAMP_TYPE_NAME = "Timestamp";

    private static final EnumerationType ENUM_TYPE = initEnumerationType(2);
    private static final TimestampType TIMESTAMP_TYPE = TimestampTypeBuilder.create().withName(TIMESTAMP_TYPE_NAME).build();

    @Test
    @DisplayName("Test CRUD_Object_Export")
    public void testCRUDObjectExport() {
        final String MODEL_NAME = "CRUD_Object_Export";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(STRING, INTEGER, DOUBLE, ENUM_TYPE, TIMESTAMP_TYPE));

        DataMember stringA = createNonMandatoryAttribute("stringA", STRING);
        DataMember integerA = createNonMandatoryAttribute("integerA", STRING);
        DataMember doubleA = createNonMandatoryAttribute("doubleA", STRING);
        DataMember timestampA = DataMemberBuilder.create()
                .withName("timestampA")
                .withMemberType(STORED)
                .withDataType(TIMESTAMP_TYPE)
                .withDefaultExpression(MODEL_NAME + "::Timestamp!now()")
                .build();

        DataMember enumA = DataMemberBuilder.create()
                .withDataType(ENUM_TYPE)
                .withName("enumA")
                .withMemberType(STORED)
                .withDefaultExpression(MODEL_NAME + "::EnumType#ENUM_1")
                .build();

        DataMember stringB = createNonMandatoryAttribute("stringB", STRING);
        DataMember integerB = createNonMandatoryAttribute("integerB", STRING);
        DataMember doubleB = createNonMandatoryAttribute("doubleB", STRING);
        DataMember timestampB = DataMemberBuilder.create()
                .withName("timestampB")
                .withMemberType(STORED)
                .withDataType(TIMESTAMP_TYPE)
                .withDefaultExpression(MODEL_NAME + "::Timestamp!now()")
                .build();
        DataMember enumB = DataMemberBuilder.create()
                .withDataType(ENUM_TYPE)
                .withName("enumB")
                .withMemberType(STORED)
                .withDefaultExpression(MODEL_NAME + "::EnumType#ENUM_2")
                .build();

        DataMember stringC = createNonMandatoryAttribute("stringC", STRING);
        DataMember integerC = createNonMandatoryAttribute("integerC", STRING);
        DataMember doubleC = createNonMandatoryAttribute("doubleC", STRING);
        DataMember timestampC = DataMemberBuilder.create()
                .withName("timestampC")
                .withMemberType(STORED)
                .withDataType(TIMESTAMP_TYPE)
                .withDefaultExpression(MODEL_NAME + "::Timestamp!now()")
                .build();
        DataMember enumC = DataMemberBuilder.create()
                .withDataType(ENUM_TYPE)
                .withName("enumC")
                .withMemberType(STORED)
                .withDefaultExpression(MODEL_NAME + "::EnumType#ENUM_1")
                .build();

        DataMember stringD = createNonMandatoryAttribute("stringD", STRING);
        DataMember integerD = createNonMandatoryAttribute("integerD", STRING);
        DataMember doubleD = createNonMandatoryAttribute("doubleD", STRING);
        DataMember timestampD = DataMemberBuilder.create()
                .withName("timestampD")
                .withMemberType(STORED)
                .withDataType(TIMESTAMP_TYPE)
                .withDefaultExpression(MODEL_NAME + "::Timestamp!now()")
                .build();
        DataMember enumD = DataMemberBuilder.create()
                .withDataType(ENUM_TYPE)
                .withName("enumD")
                .withMemberType(STORED)
                .withDefaultExpression(MODEL_NAME + "::EnumType#ENUM_2")
                .build();

        DataMember stringE = createNonMandatoryAttribute("stringE", STRING);
        DataMember integerE = createNonMandatoryAttribute("integerE", STRING);
        DataMember doubleE = createNonMandatoryAttribute("doubleE", STRING);
        DataMember timestampE = DataMemberBuilder.create()
                .withName("timestampE")
                .withMemberType(STORED)
                .withDataType(TIMESTAMP_TYPE)
                .withDefaultExpression(MODEL_NAME + "::Timestamp!now()")
                .build();
        DataMember enumE = DataMemberBuilder.create()
                .withDataType(ENUM_TYPE)
                .withName("enumE")
                .withMemberType(STORED)
                .withDefaultExpression(MODEL_NAME + "::EnumType#ENUM_1")
                .build();

        final EntityType entityD = createEntity("EntityD")
                .withAttributes(asList(
                                stringD,
                                integerD,
                                doubleD,
                                timestampD,
                                enumD
                        )
                )
                .build();
        namespaceElements.add(entityD);

        final EntityType entityE = createEntity("EntityE")
                .withAttributes(asList(
                                stringE,
                                integerE,
                                doubleE,
                                timestampE,
                                enumE
                        )
                )
                .build();
        namespaceElements.add(entityE);

        final OneWayRelationMember associationD = createRelationTo(entityD, ASSOCIATION, 0, -1);
        final OneWayRelationMember aggregationE = createRelationTo(entityE, AGGREGATION, 0, -1);

        final EntityType entityB = createEntity("EntityB")
                .withAttributes(asList(
                            stringB,
                            integerB,
                            doubleB,
                            timestampB,
                            enumB
                        )
                )
                .withRelations(asList(
                        associationD,
                        aggregationE
                ))
                .build();
        namespaceElements.add(entityB);

        final OneWayRelationMember associationDForC = createRelationTo(entityD, ASSOCIATION, 0, -1);
        final OneWayRelationMember aggregationEForC = createRelationTo(entityE, AGGREGATION, 0, -1);

        final EntityType entityC = createEntity("EntityC")
                .withAttributes(asList(
                                stringC,
                                integerC,
                                doubleC,
                                timestampC,
                                enumC
                        )
                )
                .withRelations(asList(
                        associationDForC,
                        aggregationEForC
                ))
                .build();
        namespaceElements.add(entityC);


        final OneWayRelationMember associationB = createRelationTo(entityB, ASSOCIATION, 0, -1);
        final OneWayRelationMember aggregationC = createRelationTo(entityC, AGGREGATION, 0, -1);

        final EntityType entityA = createEntity("EntityA")
                .withAttributes(asList(
                            stringA,
                            integerA,
                            doubleA,
                            timestampA,
                            enumA
                        )
                )
                .withRelations(asList(
                        associationB,
                        aggregationC
                ))
                .build();
        namespaceElements.add(entityA);

        TransferObjectType transferE = createMappedTransferObject(entityE)
                .withAttributes(asList(
                        createMappedAttribute(stringE, "stringETransfer"),
                        createMappedAttribute(integerE, "integerETransfer"),
                        createMappedAttribute(doubleE, "doubleETransfer"),
                        createMappedAttribute(timestampE, "timestampETransfer"),
                        createMappedAttribute(enumE, "enumETransfer")
                ))
                .build();
        namespaceElements.add(transferE);

        TransferObjectType transferD = createMappedTransferObject(entityD)
                .withAttributes(asList(
                        createMappedAttribute(stringD, "stringDTransfer"),
                        createMappedAttribute(integerD, "integerDTransfer"),
                        createMappedAttribute(doubleD, "doubleDTransfer"),
                        createMappedAttribute(timestampD, "timestampDTransfer"),
                        createMappedAttribute(enumD, "enumDTransfer")
                ))
                .build();
        namespaceElements.add(transferD);

        final OneWayRelationMember transferAssociationD = createMappedRelation(associationD, transferD, ASSOCIATION);
        final OneWayRelationMember transferAggregationE = createMappedRelation(aggregationE, transferE, AGGREGATION);

        TransferObjectType transferB = createMappedTransferObject(entityB)
                .withAttributes(asList(
                        createMappedAttribute(stringB, "stringBTransfer"),
                        createMappedAttribute(integerB, "integerBTransfer"),
                        createMappedAttribute(doubleB, "doubleBTransfer"),
                        createMappedAttribute(timestampB, "timestampBTransfer"),
                        createMappedAttribute(enumB, "enumBTransfer")
                ))
                .withRelations(asList(
                        transferAssociationD,
                        transferAggregationE
                ))
                .build();
        namespaceElements.add(transferB);

        final OneWayRelationMember transferAssociationDForC = createMappedRelation(associationDForC, transferD, ASSOCIATION);
        final OneWayRelationMember transferAggregationEForC = createMappedRelation(aggregationEForC, transferE, AGGREGATION);

        TransferObjectType transferC = createMappedTransferObject(entityC)
                .withAttributes(asList(
                        createMappedAttribute(stringC, "stringCTransfer"),
                        createMappedAttribute(integerC, "integerCTransfer"),
                        createMappedAttribute(doubleC, "doubleCTransfer"),
                        createMappedAttribute(timestampC, "timestampCTransfer"),
                        createMappedAttribute(enumC, "enumCTransfer")
                ))
                .withRelations(asList(
                        transferAssociationDForC,
                        transferAggregationEForC
                ))
                .build();
        namespaceElements.add(transferC);

        TransferObjectType transferA = createMappedTransferObject(entityA)
                .withAttributes(asList(
                        createMappedAttribute(stringA, "stringATransfer"),
                        createMappedAttribute(integerA, "integerATransfer"),
                        createMappedAttribute(doubleA, "doubleATransfer"),
                        createMappedAttribute(timestampA, "timestampATransfer"),
                        createMappedAttribute(enumA, "enumATransfer")
                ))
                .withRelations(asList(
                        createMappedRelation(associationB, transferB, ASSOCIATION),
                        createMappedRelation(aggregationC, transferC, AGGREGATION)
                ))
                .build();
        namespaceElements.add(transferA);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(asList(entityB, entityC, entityD, entityE, transferB, transferC, transferD, transferE), CREATE, UPDATE, DELETE))
                .withAccesses(createRelationDefinedAccessTo(asList(entityA, transferA), CREATE, UPDATE, DELETE, EXPORT))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static EnumerationType initEnumerationType(int numberOfEnumMember) {

        final EnumerationType enumerationType = EnumerationTypeBuilder.create()
                .withName(ENUM_TYPE_NAME)
                .build();
        for (int i = 1; i <= numberOfEnumMember; i++) {
            enumerationType.getMembers().add(createEnumerationMember(i));
        }
        return enumerationType;
    }

    private static EnumerationMember createEnumerationMember(int ordinal) {
        return EnumerationMemberBuilder.create()
                .withName("ENUM_" + ordinal)
                .withOrdinal(ordinal)
                .build();
    }

    private static OneWayRelationMember createRelationTo(final TransferObjectType target, RelationKind relationKind, int lower, int upper) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withLower(lower)
                .withUpper(upper)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withExportable(true)
                .withMemberType(STORED)
                .withRelationKind(relationKind)
                .build();
    }

}
