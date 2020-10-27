package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.RelationKind;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.TwoWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TwoWayRelationMemberBuilder;
import hu.blackbelt.runtime.judo.platform.itest.CRUD_Object_Relation_bidirectional_e2eStored.Cardinality;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.CRUD_Object_Relation_bidirectional_e2eStored.Cardinality.createCardinality;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_bidirectional_m2mMapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_bidirectional_m2mMapped")
    public void testCRUDObjectRelationBidirectionalm2mMapped() {
        final String MODEL_NAME = "CRUD_Object_Relation_bidirectional_m2mMapped";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        // [0..1] <---> [0..1]
        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A").build();
        namespaceElements.add(entityA);
        final TransferObjectType transferEntityA = createMappedTransferObjectWithMappedAttributes(entityA).build();
        namespaceElements.add(transferEntityA);

        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B").build();
        namespaceElements.add(entityB);
        final TransferObjectType transferEntityB = createMappedTransferObjectWithMappedAttributes(entityB).build();
        namespaceElements.add(transferEntityB);

        addBidirectionalVariation(transferEntityA, transferEntityB, createCardinality(0, 1), createCardinality(0, 1));

        // [0..1] <---> [1..1]
        final EntityType entityC = createEntityWithIntegerAttribute("Entity_C").build();
        namespaceElements.add(entityC);
        final TransferObjectType transferEntityC = createMappedTransferObjectWithMappedAttributes(entityC).build();
        namespaceElements.add(transferEntityC);

        final EntityType entityD = createEntityWithIntegerAttribute("Entity_D").build();
        namespaceElements.add(entityD);
        final TransferObjectType transferEntityD = createMappedTransferObjectWithMappedAttributes(entityD).build();
        namespaceElements.add(transferEntityD);

        addBidirectionalVariation(transferEntityC, transferEntityD, createCardinality(0, 1), createCardinality(1, 1));

        // [0..1] <---> [0..*]
        final EntityType entityE = createEntityWithIntegerAttribute("Entity_E").build();
        namespaceElements.add(entityE);
        final TransferObjectType transferEntityE = createMappedTransferObjectWithMappedAttributes(entityE).build();
        namespaceElements.add(transferEntityE);

        final EntityType entityF = createEntityWithIntegerAttribute("Entity_F").build();
        namespaceElements.add(entityF);
        final TransferObjectType transferEntityF = createMappedTransferObjectWithMappedAttributes(entityF).build();
        namespaceElements.add(transferEntityF);

        addBidirectionalVariation(transferEntityE, transferEntityF, createCardinality(0, 1), createCardinality(0, -1));

        // [1..1] <---> [0..*]
        final EntityType entityG = createEntityWithIntegerAttribute("Entity_G").build();
        namespaceElements.add(entityG);
        final TransferObjectType transferEntityG = createMappedTransferObjectWithMappedAttributes(entityG).build();
        namespaceElements.add(transferEntityG);

        final EntityType entityH = createEntityWithIntegerAttribute("Entity_H").build();
        namespaceElements.add(entityH);
        final TransferObjectType transferEntityH = createMappedTransferObjectWithMappedAttributes(entityH).build();
        namespaceElements.add(transferEntityH);

        addBidirectionalVariation(transferEntityG, transferEntityH, createCardinality(1, 1), createCardinality(0, -1));

        // [0..*] <---> [0..*]
        final EntityType entityI = createEntityWithIntegerAttribute("Entity_I").build();
        namespaceElements.add(entityI);
        final TransferObjectType transferEntityI = createMappedTransferObjectWithMappedAttributes(entityI).build();
        namespaceElements.add(transferEntityI);

        final EntityType entityJ = createEntityWithIntegerAttribute("Entity_J").build();
        namespaceElements.add(entityJ);
        final TransferObjectType transferEntityJ = createMappedTransferObjectWithMappedAttributes(entityJ).build();
        namespaceElements.add(transferEntityJ);

        addBidirectionalVariation(transferEntityI, transferEntityJ, createCardinality(0, -1), createCardinality(0, -1));

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(asList(
                        transferEntityA,
                        transferEntityB,
                        transferEntityC,
                        transferEntityD,
                        transferEntityE,
                        transferEntityF,
                        transferEntityG,
                        transferEntityH,
                        transferEntityI,
                        transferEntityJ
                ), CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        // TODO enable itest
        build(MODEL_NAME, namespaceElements, log);
//        build(MODEL_NAME, namespaceElements, log, false);
    }

    private void addBidirectionalVariation(final TransferObjectType transferEntity1,
                                           final TransferObjectType transferEntity2,
                                           final Cardinality cardinality1,
                                           final Cardinality cardinality2) {
        final EntityType entity1 = (EntityType) transferEntity1.getMapping().getTarget();
        final EntityType entity2 = (EntityType) transferEntity2.getMapping().getTarget();

        final TwoWayRelationMember toEntity1;
        entity2.getRelations().add(
                toEntity1 = TwoWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entity1.getName()))
                        .withTarget(entity1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withLower(cardinality1.lower)
                        .withUpper(cardinality1.upper)
                        .withReverseCascadeDelete(cardinality1.lower == 1)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build());

        final TwoWayRelationMember toEntity2;
        entity1.getRelations().add(
                toEntity2 = TwoWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entity2.getName()))
                        .withTarget(entity2)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withLower(cardinality2.lower)
                        .withUpper(cardinality2.upper)
                        .withReverseCascadeDelete(cardinality2.lower == 1)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build());

        toEntity1.setPartner(toEntity2);
        toEntity2.setPartner(toEntity1);

        RelationKind relationKind1 = ASSOCIATION;
        RelationKind relationKind2 = ASSOCIATION;
        if(cardinality1.lower == 1) {
            relationKind1 = AGGREGATION;
        } else if(cardinality2.lower == 1) {
            relationKind2 = AGGREGATION;
        }

        transferEntity1.getRelations().add(createMappedRelation(toEntity2, transferEntity2, relationKind2));
        transferEntity2.getRelations().add(createMappedRelation(toEntity1, transferEntity1, relationKind1));
    }

}
