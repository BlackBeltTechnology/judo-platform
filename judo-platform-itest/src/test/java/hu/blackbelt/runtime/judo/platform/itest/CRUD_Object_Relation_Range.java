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

        OneWayRelationMember wheel_association0_1 = OneWayRelationMemberBuilder.create().withName("Wheel_Association0_1")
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
                wheel_association0_1
        );

        OneWayRelationMember wheel_association0_unl = OneWayRelationMemberBuilder.create().withName("Wheel_Association0_unl")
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
                wheel_association0_unl
        );

        OneWayRelationMember wheel_association1_1 = OneWayRelationMemberBuilder.create().withName("Wheel_Association1_1")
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
                wheel_association1_1
        );

        OneWayRelationMember wheel_comp0_unl = OneWayRelationMemberBuilder.create().withName("Wheel_Comp0_unl")
                .withLower(0)
                .withUpper(-1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelationKind(RelationKind.COMPOSITION)
                .withMemberType(STORED)
                .withRangeType(RangeType.DERIVED)
                .withTarget(tire)
                .withRangeExpression("Tire!filter(w | w.width < 20.1)")
                .build();

        wheel.getRelations().add(
                wheel_comp0_unl
        );

        OneWayRelationMember wheel_comp1_1 = OneWayRelationMemberBuilder.create().withName("Wheel_Comp1_1")
                .withLower(1)
                .withUpper(1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelationKind(RelationKind.COMPOSITION)
                .withMemberType(STORED)
                .withRangeType(RangeType.DERIVED)
                .withTarget(tire)
                .withRangeExpression("Tire!filter(g | g.height > 10)")
                .build();

        wheel.getRelations().add(
                wheel_comp1_1
        );

        OneWayRelationMember wheel_comp0_1 = OneWayRelationMemberBuilder.create().withName("Wheel_Comp0_1")
                .withLower(0)
                .withUpper(1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withRelationKind(RelationKind.COMPOSITION)
                .withMemberType(STORED)
                .withRangeType(RangeType.DERIVED)
                .withTarget(tire)
                .withRangeExpression("Tire!filter(t | t.height == 20)")
                .build();

        wheel.getRelations().add(
                wheel_comp0_1
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("WheelTO_Mapped_Comp0_unl")
                        .withLower(wheel_comp0_unl.getLower())
                        .withUpper(wheel_comp0_unl.getUpper())
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(wheel_comp0_unl)
                        .withTarget(tireTO)
                        .withRangeExpression(wheel_comp0_unl.getRangeExpression())
                        .withRangeType(wheel_comp0_unl.getRangeType())
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("WheelTO_Mapped_Aggr0_1")
                        .withLower(wheel_association0_1.getLower())
                        .withUpper(wheel_association0_1.getUpper())
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(wheel_association0_1)
                        .withTarget(tireTO)
                        .withRangeExpression(wheel_association0_1.getRangeExpression())
                        .withRangeType(wheel_association0_1.getRangeType())
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("WheelTO_Mapped_Aggr1_1")
                        .withLower(wheel_association1_1.getLower())
                        .withUpper(wheel_association1_1.getUpper())
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(wheel_association1_1)
                        .withTarget(tireTO)
                        .withRangeExpression(wheel_association1_1.getRangeExpression())
                        .withRangeType(wheel_association1_1.getRangeType())
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("WheelTO_Transient_Aggr0_1")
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
                OneWayRelationMemberBuilder.create().withName("WheelTO_Transient_Aggr1_1")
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
                OneWayRelationMemberBuilder.create().withName("WheelTO_Mapped_Comp1_1")
                        .withLower(wheel_comp1_1.getLower())
                        .withUpper(wheel_comp1_1.getUpper())
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(wheel_comp1_1)
                        .withTarget(tireTO)
                        .withRangeExpression(wheel_comp1_1.getRangeExpression())
                        .withRangeType(wheel_comp1_1.getRangeType())
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("WheelTO_Mapped_Comp0_1")
                        .withLower(wheel_comp0_1.getLower())
                        .withUpper(wheel_comp0_1.getUpper())
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(wheel_comp0_1)
                        .withTarget(tireTO)
                        .withRangeExpression(wheel_comp0_1.getRangeExpression())
                        .withRangeType(wheel_comp0_1.getRangeType())
                        .build()
        );

        wheelTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("WheelTO_Transient_Aggr0_unl")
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
                OneWayRelationMemberBuilder.create().withName("WheelTO_Mapped_Aggr0_unl")
                        .withLower(wheel_association0_unl.getLower())
                        .withUpper(wheel_association0_unl.getUpper())
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MAPPED)
                        .withBinding(wheel_association0_unl)
                        .withTarget(tireTO)
                        .withRangeExpression(wheel_association0_unl.getRangeExpression())
                        .withRangeType(wheel_association0_unl.getRangeType())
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
