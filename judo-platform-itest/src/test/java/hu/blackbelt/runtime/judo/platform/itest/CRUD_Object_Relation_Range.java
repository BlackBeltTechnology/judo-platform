package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.ui.TransferObjectForm;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.HUMAN;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newDataMemberBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_Range {

    private static final String MODEL_NAME = "CRUD_Object_Relation_Range";

    @Test
    @DisplayName("Test CRUD_Object_Relation_Range")
    public void testRelationRange() {

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(DOUBLE));

        final EntityType wheel = createEntity("Wheel")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("width")
                                .withDataType(DOUBLE)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build(),
                        newDataMemberBuilder()
                                .withName("height")
                                .withDataType(DOUBLE)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(wheel);

        final TransferObjectType wheelTO = createMappedTransferObjectWithMappedAttributes(wheel, "WheelTO").build();
        namespaceElements.add(wheelTO);

        final EntityType tire = createEntity("Tire")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("width")
                                .withDataType(DOUBLE)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build(),
                        newDataMemberBuilder()
                                .withName("height")
                                .withDataType(DOUBLE)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(tire);

        final TransferObjectType tireTO = createMappedTransferObjectWithMappedAttributes(tire, "TireTO").build();
        namespaceElements.add(tireTO);

        OneWayRelationMember tireAssociationOptional = OneWayRelationMemberBuilder.create().withName("TireAssociationOptional")
                .withLower(0)
                .withUpper(1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelationKind(RelationKind.ASSOCIATION)
                .withMemberType(STORED)
                .withRangeType(RangeType.DERIVED)
                .withTarget(tire)
                .withRangeExpression("Tire!filter(w | w.width < 20.1)")
                .build();

        wheel.getRelations().add(
                tireAssociationOptional
        );

        OneWayRelationMember tireAssociationCollection = OneWayRelationMemberBuilder.create().withName("TireAssociationCollection")
                .withLower(0)
                .withUpper(-1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelationKind(RelationKind.ASSOCIATION)
                .withMemberType(STORED)
                .withRangeType(RangeType.DERIVED)
                .withTarget(tire)
                .withRangeExpression("Tire!filter(g | g.height > 10)")
                .build();
        wheel.getRelations().add(
                tireAssociationCollection
        );

        OneWayRelationMember tireAssociationRequired = OneWayRelationMemberBuilder.create().withName("TireAssociationRequired")
                .withLower(1)
                .withUpper(1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelationKind(RelationKind.ASSOCIATION)
                .withMemberType(STORED)
                .withRangeType(RangeType.DERIVED)
                .withTarget(tire)
                .withRangeExpression("Tire!filter(t | t.height == 20)")
                .build();

        wheel.getRelations().add(
                tireAssociationRequired
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("TireTOMappedAggregationOptional")
                        .withLower(tireAssociationOptional.getLower())
                        .withUpper(tireAssociationOptional.getUpper())
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(tireAssociationOptional)
                        .withTarget(tireTO)
                        .withRangeExpression(tireAssociationOptional.getRangeExpression())
                        .withRangeType(tireAssociationOptional.getRangeType())
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("TireTOMappedAggregationRequired")
                        .withLower(tireAssociationRequired.getLower())
                        .withUpper(tireAssociationRequired.getUpper())
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(tireAssociationRequired)
                        .withTarget(tireTO)
                        .withRangeExpression(tireAssociationRequired.getRangeExpression())
                        .withRangeType(tireAssociationRequired.getRangeType())
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("TireTOTransientAggregationOptional")
                        .withLower(0)
                        .withUpper(1)
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(TRANSIENT)
                        .withRangeType(RangeType.DERIVED)
                        .withRangeExpression("Tire!filter(t | t.height == 20)")
                        .withTarget(tireTO)
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("TireTOTransientAggregationRequired")
                        .withLower(1)
                        .withUpper(1)
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(TRANSIENT)
                        .withRangeType(RangeType.DERIVED)
                        .withRangeExpression("Tire!filter(t | t.height == 20)")
                        .withTarget(tireTO)
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("TireTOTransientAggregationCollection")
                        .withLower(0)
                        .withUpper(1)
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(TRANSIENT)
                        .withRangeType(RangeType.DERIVED)
                        .withRangeExpression("Tire!filter(t | t.height == 20)")
                        .withTarget(tireTO)
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("TireTOMappedAggregationCollection")
                        .withLower(tireAssociationCollection.getLower())
                        .withUpper(tireAssociationCollection.getUpper())
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(tireAssociationCollection)
                        .withTarget(tireTO)
                        .withRangeExpression(tireAssociationCollection.getRangeExpression())
                        .withRangeType(tireAssociationCollection.getRangeType())
                        .build()
        );

        final ActorType userActor = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(HUMAN)
                .withAccesses(createRelationDefinedAccessTo(wheel, CREATE, UPDATE, DELETE))
                .withAccesses(createRelationDefinedAccessTo(tire, CREATE, UPDATE, DELETE))
                .withAccesses(createRelationDefinedAccessTo(wheelTO, CREATE, UPDATE, DELETE))
                .withAccesses(createRelationDefinedAccessTo(tireTO, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(userActor);

        build(MODEL_NAME, namespaceElements, log);
    }

}
