package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.TwoWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder.create;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.camelCase;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_bidirectional_e2eStored implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_bidirectional_e2eStored")
    public void testCRUDObjectRelationBidirectionale2eStored() {
        // TODO test cascade delete
        // TODO replace thorugh -> through in collection
        // TODO replace entit_ -> entity_ in collection
        final String MODEL_NAME = "CRUD_Object_Relation_bidirectional_e2eStored";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        /////////////////////////////////////////
        // [0..1] <----> [0..1] /////////////////
        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .build();
        entityA.setMapping(create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .build();
        entityB.setMapping(create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        addBidirectionalVariation(entityA, entityB, new Cardinality(0, 1), new Cardinality(0, 1));

        /////////////////////////////////////////
        // [0..*] <----> [0..1] /////////////////
        final EntityType entityC = EntityTypeBuilder.create()
                .withName("Entity_C")
                .build();
        entityC.setMapping(create().withTarget(entityC).build());
        namespaceElements.add(entityC);

        final EntityType entityD = EntityTypeBuilder.create()
                .withName("Entity_D")
                .build();
        entityD.setMapping(create().withTarget(entityD).build());
        namespaceElements.add(entityD);

        addBidirectionalVariation(entityC, entityD, new Cardinality(0, -1), new Cardinality(0, 1));

        /////////////////////////////////////////
        // [0..*] <----> [0..*] /////////////////
        final EntityType entityE = EntityTypeBuilder.create()
                .withName("Entity_E")
                .build();
        entityE.setMapping(create().withTarget(entityE).build());
        namespaceElements.add(entityE);

        final EntityType entityF = EntityTypeBuilder.create()
                .withName("Entity_F")
                .build();
        entityF.setMapping(create().withTarget(entityF).build());
        namespaceElements.add(entityF);

        addBidirectionalVariation(entityE, entityF, new Cardinality(0, -1), new Cardinality(0, -1));

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(OperationBuilder.create()
                        .withName("deleteAll")
                        .withBinding("")
                        .withStateful(true)
                        .withCustomImplementation(false)
                        .withOperationType(OperationType.STATIC)
                        .withBody("" +
                                "delete " + MODEL_NAME + "::" + entityA.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityB.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityC.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityD.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityE.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityF.getName() + "\n")
                        .build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityA.getName())
                                .withTarget(entityA)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityA.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityB.getName())
                                .withTarget(entityB)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityB.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityC.getName())
                                .withTarget(entityC)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityC.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityD.getName())
                                .withTarget(entityD)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityD.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityE.getName())
                                .withTarget(entityE)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityE.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityF.getName())
                                .withTarget(entityF)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityF.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

    @AllArgsConstructor
    private static class Cardinality {
        private final int lower;
        private final int upper;
    }

    private void addBidirectionalVariation(final EntityType entity1, final EntityType entity2,
                                           final Cardinality fromCardinality,
                                           final Cardinality toCardinality) {
        entity1.getAttributes().add(DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build());

        entity2.getAttributes().add(DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build());

        final TwoWayRelationMember toEntity1 = TwoWayRelationMemberBuilder.create()
                .withName(camelCase(entity1.getName()))
                .withTarget(entity1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withLower(fromCardinality.lower)
                .withUpper(fromCardinality.upper)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .build();

        final TwoWayRelationMember toEntity2 = TwoWayRelationMemberBuilder.create()
                .withName(camelCase(entity2.getName()))
                .withTarget(entity2)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withLower(toCardinality.lower)
                .withUpper(toCardinality.upper)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .withPartner(toEntity1)
                .build();
        toEntity1.setPartner(toEntity2);

        entity1.getRelations().add(toEntity2);
        entity2.getRelations().add(toEntity1);
    }

}
