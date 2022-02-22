package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.*;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.TRANSIENT;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static java.lang.String.format;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Operations_range {

    private static final String STRING_ATTR_NAME = "name";
    private static final String INT_ATTR_NAME = "rewarded";
    private static final String MODEL_NAME = "CRUD_Object_Operations_range";

    @Test
    @DisplayName("Test CRUD_Object_Operations_range")
    public void testCRUDObjectOperations() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        ///////////////////////////////////////////
        // CREATURE ///////////////////////////////
        final EntityType creature = createEntity("Creature")
                .withAttributes(DataMemberBuilder.create()
                                .withName(STRING_ATTR_NAME)
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build(),
                        DataMemberBuilder.create()
                                .withName(INT_ATTR_NAME)
                                .withDataType(INTEGER)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(creature);

        final TransferObjectType creatureTO = createMappedTransferObjectWithMappedAttributes(creature).build();
        namespaceElements.add(creatureTO);

        ///////////////////////////////////////////
        // PLANET ///////////////////////////////
        final EntityType planet = createEntity("Planet")
                .withAttributes(DataMemberBuilder.create()
                                        .withName(STRING_ATTR_NAME)
                                        .withDataType(STRING)
                                        .withMemberType(STORED)
                                        .withRequired(false)
                                        .build())
                .withRelations(OneWayRelationMemberBuilder.create().withName("creatures")
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withRelationKind(RelationKind.ASSOCIATION)
                        .withMemberType(STORED)
                        .withTarget(creature)
                        .withTargetDefinedCRUD(false)
                        .build())
                .build();
        namespaceElements.add(planet);

        final TransferObjectType planetTO = createMappedTransferObjectWithMappedAttributes(planet).build();
        namespaceElements.add(planetTO);

        planetTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("creatures")
                    .withLower(0)
                    .withUpper(-1)
                    .withCreateable(true)
                    .withUpdateable(true)
                    .withDeleteable(true)
                    .withRelationKind(RelationKind.AGGREGATION)
                    .withMemberType(MemberType.MAPPED)
                    .withBinding(planet.getRelations().get(0))
                    .withTarget(creatureTO)
                    .withTargetDefinedCRUD(false)
                    .build()
        );

        ///////////////////////////////////////////
        // SIGN ///////////////////////////////
        final EntityType sign = createEntity("Sign")
                .withAttributes(DataMemberBuilder.create()
                                        .withName(STRING_ATTR_NAME)
                                        .withDataType(STRING)
                                        .withMemberType(STORED)
                                        .withRequired(false)
                                        .build())
                .withRelations(OneWayRelationMemberBuilder.create().withName("creatures")
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withRelationKind(RelationKind.ASSOCIATION)
                        .withMemberType(STORED)
                        .withTarget(creature)
                        .withTargetDefinedCRUD(false)
                        .build())
                .build();
        namespaceElements.add(sign);

        final TransferObjectType signTO = createMappedTransferObjectWithMappedAttributes(sign).build();
        namespaceElements.add(signTO);

        signTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("creatures")
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MemberType.MAPPED)
                        .withBinding(sign.getRelations().get(0))
                        .withTarget(creatureTO)
                        .withTargetDefinedCRUD(false)
                        .build()
        );

        ///////////////////////////////////////////
        // CREATUREINPUT ///////////////////////////////
        final TransferObjectType creatureInput = TransferObjectTypeBuilder.create().withName("CreatureInput")
                        .withAttributes(
                                DataMemberBuilder.create().withName("name")
                                        .withDataType(STRING)
                                        .withMemberType(TRANSIENT)
                                        .build()
                        ).build();
        namespaceElements.add(creatureInput);

        // MAPPED OPERATION WITH MAPPED INPUT
        createMappedOperationWithInput(planet, planetTO, creatureTO, "rewardCreature", "(mutable input).rewarded = input.rewarded + 1", 1, 1, RangeType.DERIVED, "self.creatures");
        // MAPPED OPERATION WITH UNMAPPED INPUT
        createMappedOperationWithInput(planet, planetTO, creatureInput, "createCreature", "new " + MODEL_NAME + "::Creature(name = input.name, rewarded = 0)", 1, 1, RangeType.ANY, "");

        // STATIC OPERATION WITH MAPPED INPUT
        createStaticOperationWithInput(planetTO, signTO, "sendSign", "for (c in " + MODEL_NAME + "::Creature) (mutable input).creatures += c", 1, 1, RangeType.DERIVED, MODEL_NAME + "::Sign!filter(s | s.creatures!count() > 1)");
        // STATIC OPERATION WITH UNMAPPED INPUT
        createStaticOperationWithInput(signTO, creatureInput, "createCreature", "new " + MODEL_NAME + "::Creature(name = input.name, rewarded = 0)", 1, 1, RangeType.ANY, "");

        ///////////////////////////////////////////
        // ACCESS_POINT ///////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(
                        asList(creature, planet, sign, creatureTO, planetTO, signTO), CREATE))
                .build();
        namespaceElements.add(actorType);
        namespaceElements.add(INTEGER);
        namespaceElements.add(STRING);
        build(MODEL_NAME, namespaceElements, log);
    }

    private static void createMappedOperationWithInput(
            final EntityType entityOwner,
            final TransferObjectType transferObjectTypeOwner,
            final TransferObjectType input,
            final String name,
            final String body,
            final int lower,
            final int upper,
            final RangeType rangeType,
            final String rangeExpression) {

        transferObjectTypeOwner.getOperations().add(OperationBuilder.create()
                .withName(name)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(input)
                        .withLower(lower)
                        .withUpper(upper)
                        .withRangeType(rangeType)
                        .withRangeExpression(rangeExpression))
                .withBinding(name)
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(MAPPED)
                .build());

        entityOwner.getOperations().add(OperationBuilder.create()
                .withName(name)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(input)
                        .withLower(lower)
                        .withUpper(upper)
                        .withRangeType(rangeType)
                        .withRangeExpression(rangeExpression))
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withBody(body)
                .withBinding(name)
                .build());
    }

    private static void createStaticOperationWithInput(
            final TransferObjectType owner,
            final TransferObjectType input,
            final String name,
            final String body,
            final int lower,
            final int upper,
            final RangeType rangeType,
            final String rangeExpression) {

        owner.getOperations().add(OperationBuilder.create()
                .withName(name)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(input)
                        .withLower(lower)
                        .withUpper(upper)
                        .withRangeType(rangeType)
                        .withRangeExpression(rangeExpression))
                .withBinding(name)
                .withStateful(true)
                .withCustomImplementation(false)
                .withBody(body)
                .withOperationType(STATIC)
                .build());
    }
}
