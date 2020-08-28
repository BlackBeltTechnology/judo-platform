package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.runtime.judo.platform.itest.CRUD_Object_Relation_bidirectional_e2eStored.Cardinality;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder.create;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.toLowerFirst;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_bidirectional_m2mMapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_bidirectional_m2mMapped")
    public void testCRUDObjectRelationBidirectionalm2mMapped() {
        final String MODEL_NAME = "CRUD_Object_Relation_bidirectional_m2mMapped";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(Integer));

        /////////////////////////////////////////
        // [0..1] <----> [0..1] /////////////////
        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final TransferObjectType transferEntityA = create()
                .withName("Transfer" + entityA.getName())
                .withMapping(MappingBuilder.create().withTarget(entityA).build())
                .build();
        namespaceElements.add(transferEntityA);

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = create()
                .withName("Transfer" + entityB.getName())
                .withMapping(MappingBuilder.create().withTarget(entityB).build())
                .build();
        namespaceElements.add(transferEntityB);

        addBidirectionalVariation(entityA, transferEntityA, entityB, transferEntityB,
                new Cardinality(0, 1), new Cardinality(0, 1));

        /////////////////////////////////////////
        // [0..*] <----> [0..1] /////////////////
        final EntityType entityC = EntityTypeBuilder.create()
                .withName("Entity_C")
                .build();
        entityC.setMapping(MappingBuilder.create().withTarget(entityC).build());
        namespaceElements.add(entityC);

        final TransferObjectType transferEntityC = create()
                .withName("Transfer" + entityC.getName())
                .withMapping(MappingBuilder.create().withTarget(entityC).build())
                .build();
        namespaceElements.add(transferEntityC);

        final EntityType entityD = EntityTypeBuilder.create()
                .withName("Entity_D")
                .build();
        entityD.setMapping(MappingBuilder.create().withTarget(entityD).build());
        namespaceElements.add(entityD);

        final TransferObjectType transferEntityD = create()
                .withName("Transfer" + entityD.getName())
                .withMapping(MappingBuilder.create().withTarget(entityD).build())
                .build();
        namespaceElements.add(transferEntityD);

        addBidirectionalVariation(entityC, transferEntityC, entityD, transferEntityD,
                new Cardinality(0, -1), new Cardinality(0, 1));

        /////////////////////////////////////////
        // [0..*] <----> [0..*] /////////////////
        final EntityType entityE = EntityTypeBuilder.create()
                .withName("Entity_E")
                .build();
        entityE.setMapping(MappingBuilder.create().withTarget(entityE).build());
        namespaceElements.add(entityE);

        final TransferObjectType transferEntityE = create()
                .withName("Transfer" + entityE.getName())
                .withMapping(MappingBuilder.create().withTarget(entityE).build())
                .build();
        namespaceElements.add(transferEntityE);

        final EntityType entityF = EntityTypeBuilder.create()
                .withName("Entity_F")
                .build();
        entityF.setMapping(MappingBuilder.create().withTarget(entityF).build());
        namespaceElements.add(entityF);

        final TransferObjectType transferEntityF = create()
                .withName("Transfer" + entityF.getName())
                .withMapping(MappingBuilder.create().withTarget(entityF).build())
                .build();
        namespaceElements.add(transferEntityF);

        addBidirectionalVariation(entityE, transferEntityE, entityF, transferEntityF,
                new Cardinality(0, -1), new Cardinality(0, -1));

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final TransferObjectType accessPoint = create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(OperationBuilder.create()
                        .withName("deleteAll")
                        .withBinding("")
                        .withStateful(true)
                        .withCustomImplementation(false)
                        .withOperationType(STATIC)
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
                                .withName("accessTo" + transferEntityA.getName())
                                .withTarget(transferEntityA)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityA.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityB.getName())
                                .withTarget(transferEntityB)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityB.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityC.getName())
                                .withTarget(transferEntityC)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityC.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityD.getName())
                                .withTarget(transferEntityD)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityD.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityE.getName())
                                .withTarget(transferEntityE)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityE.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityF.getName())
                                .withTarget(transferEntityF)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityF.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private void addBidirectionalVariation(final EntityType entity1,
                                           final TransferObjectType transferEntity1,
                                           final EntityType entity2,
                                           final TransferObjectType transferEntity2,
                                           final Cardinality cardinality1,
                                           final Cardinality cardinality2) {
        final DataMember entity1number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build();
        final DataMember entity2number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(Integer)
                .build();

        entity1.getAttributes().add(entity1number);
        entity2.getAttributes().add(entity2number);

        final TwoWayRelationMember toEntity1 = TwoWayRelationMemberBuilder.create()
                .withName(toLowerFirst(entity1.getName()))
                .withTarget(entity1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withLower(cardinality1.lower)
                .withUpper(cardinality1.upper)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .build();

        final TwoWayRelationMember toEntity2 = TwoWayRelationMemberBuilder.create()
                .withName(toLowerFirst(entity2.getName()))
                .withTarget(entity2)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withLower(cardinality2.lower)
                .withUpper(cardinality2.upper)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .withPartner(toEntity1)
                .build();
        toEntity1.setPartner(toEntity2);

        entity1.getRelations().add(toEntity2);
        entity2.getRelations().add(toEntity1);

        transferEntity1.getAttributes().add(DataMemberBuilder.create()
                .withName("number")
                .withBinding(entity1number)
                .withRequired(true)
                .withMemberType(MAPPED)
                .withDataType(Integer)
                .build());

        transferEntity2.getAttributes().add(DataMemberBuilder.create()
                .withName("number")
                .withBinding(entity2number)
                .withRequired(true)
                .withMemberType(MAPPED)
                .withDataType(Integer)
                .build());

        final OneWayRelationMember toTransferEntity1 = OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(transferEntity1.getName()))
                .withTarget(transferEntity1)
                .withBinding(toEntity1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withLower(cardinality1.lower)
                .withUpper(cardinality1.upper)
                .withMemberType(MAPPED)
                .withRelationKind(ASSOCIATION)
                .build();

        final OneWayRelationMember toTransferEntity2 = OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(transferEntity2.getName()))
                .withTarget(transferEntity2)
                .withBinding(toEntity2)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withLower(cardinality2.lower)
                .withUpper(cardinality2.upper)
                .withMemberType(MAPPED)
                .withRelationKind(ASSOCIATION)
                .build();

        transferEntity1.getRelations().add(toTransferEntity2);
        transferEntity2.getRelations().add(toTransferEntity1);

    }

}
