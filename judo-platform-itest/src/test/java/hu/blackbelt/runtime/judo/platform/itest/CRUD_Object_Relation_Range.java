package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.HUMAN;
import static hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccesspointBuilders.newActorTypeBuilder;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.TRANSIENT;
import static hu.blackbelt.judo.meta.esm.structure.RangeType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_Range {

    private static final String MODEL_NAME = "CRUD_Object_Relation_Range";

    @Test
    @DisplayName("Test CRUD_Object_Relation_Range")
    public void testRelationRange() {
        StringType stringShort = TypeBuilders.newStringTypeBuilder().withName("StringShort").withMaxLength(5).build();

        ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(List.of(DOUBLE, stringShort));

        EntityType tire = createEntity("Tire")
                .withAttributes(createNonMandatoryAttribute("width", DOUBLE),
                                createNonMandatoryAttribute("height", DOUBLE),
                                createNonMandatoryAttribute("str", stringShort))
                .build();
        namespaceElements.add(tire);

        TransferObjectType tireTO = createMappedTransferObjectWithMappedAttributes(tire, "TireTO").build();
        namespaceElements.add(tireTO);

        OneWayRelationMember tireAssociationOptional = createRangedRelation("TireAssociationOptional", tire, 0, 1, "Tire!filter(w | w.width < 20.1)");
        OneWayRelationMember tireAssociationRequired = createRangedRelation("TireAssociationRequired", tire, 1, 1, "Tire!filter(t | t.height == 20)");
        OneWayRelationMember tireAssociationCollection = createRangedRelation("TireAssociationCollection", tire, 0, -1, "Tire!filter(g | g.height > 10)");
        EntityType wheel = createEntity("Wheel")
                .withRelations(tireAssociationOptional, tireAssociationRequired, tireAssociationCollection)
                .build();
        namespaceElements.add(wheel);

        TransferObjectType wheelTO = createMappedTransferObject(wheel, "WheelTO")
                .withRelations(createMappedRelation("TireTOMappedAggregationOptional", tireAssociationOptional, tireTO, AGGREGATION),
                               createMappedRelation("TireTOMappedAggregationRequired", tireAssociationRequired, tireTO, AGGREGATION),
                               createMappedRelation("TireTOMappedAggregationCollection", tireAssociationCollection, tireTO, AGGREGATION),
                               createTransientAggregation(tireTO, "TireTOTransientAggregationOptional", 0, 1, "Tire!filter(t | t.height == 20)"),
                               createTransientAggregation(tireTO, "TireTOTransientAggregationRequired", 1, 1, "Tire!filter(t | t.height == 20)"),
                               createTransientAggregation(tireTO, "TireTOTransientAggregationCollection", 0, -1, "Tire!filter(t | t.height == 20)"))
                .build();
        namespaceElements.add(wheelTO);

        ActorType userActor = newActorTypeBuilder()
                .withName(ACTOR)
                .withKind(HUMAN)
                .withAnonymous(true)
                .withAccesses(createRelationDefinedAccessTo(wheel, CREATE, UPDATE, DELETE),
                              createRelationDefinedAccessTo(tire, CREATE, UPDATE, DELETE),
                              createRelationDefinedAccessTo(wheelTO, CREATE, UPDATE, DELETE),
                              createRelationDefinedAccessTo(tireTO, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(userActor);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static OneWayRelationMember createTransientAggregation(TransferObjectType tireTO, String name, int lower, int upper, String rangeExpression) {
        return OneWayRelationMemberBuilder.create()
                                          .withName(name)
                                          .withTarget(tireTO)
                                          .withRangeType(DERIVED)
                                          .withMemberType(TRANSIENT)
                                          .withRelationKind(AGGREGATION)
                                          .withLower(lower).withUpper(upper)
                                          .withRangeExpression(rangeExpression)
                                          .build();
    }

    private static OneWayRelationMember createRangedRelation(String name, EntityType target, int lower, int upper, String rangeExpression) {
        return OneWayRelationMemberBuilder.create()
                                          .withName(name)
                                          .withTarget(target)
                                          .withCreateable(true)
                                          .withUpdateable(true)
                                          .withDeleteable(true)
                                          .withMemberType(STORED)
                                          .withRangeType(DERIVED)
                                          .withRelationKind(ASSOCIATION)
                                          .withLower(lower).withUpper(upper)
                                          .withRangeExpression(rangeExpression)
                                          .build();
    }

}
