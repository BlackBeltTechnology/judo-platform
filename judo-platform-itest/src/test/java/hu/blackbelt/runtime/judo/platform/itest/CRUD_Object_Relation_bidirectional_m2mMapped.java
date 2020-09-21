package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TwoWayRelationMemberBuilder;
import hu.blackbelt.runtime.judo.platform.itest.CRUD_Object_Relation_bidirectional_e2eStored.Cardinality;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder.create;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_bidirectional_m2mMapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_bidirectional_m2mMapped")
    public void testCRUDObjectRelationBidirectionalm2mMapped() {
        // TODO full refactor
        // BUG TODO refactor with [1..1] relation
        final String MODEL_NAME = "CRUD_Object_Relation_bidirectional_m2mMapped";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        /////////////////////////////////////////
        // [0..1] <----> [0..1] /////////////////
        final EntityType entityA = createEntity("Entity_A").build();
        namespaceElements.add(entityA);

        final TransferObjectType transferEntityA = createMappedTransferObject(entityA).build();
        namespaceElements.add(transferEntityA);

        final EntityType entityB = createEntity("Entity_B").build();
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = createMappedTransferObject(entityB).build();
        namespaceElements.add(transferEntityB);

        addBidirectionalVariation(entityA, transferEntityA, entityB, transferEntityB,
                new Cardinality(0, 1), new Cardinality(0, 1));

        /////////////////////////////////////////
        // [0..*] <----> [0..1] /////////////////
        final EntityType entityC = createEntity("Entity_C").build();
        namespaceElements.add(entityC);

        final TransferObjectType transferEntityC = createMappedTransferObject(entityC).build();
        namespaceElements.add(transferEntityC);

        final EntityType entityD = createEntity("Entity_D").build();
        namespaceElements.add(entityD);

        final TransferObjectType transferEntityD = createMappedTransferObject(entityD).build();
        namespaceElements.add(transferEntityD);

        addBidirectionalVariation(entityC, transferEntityC, entityD, transferEntityD,
                new Cardinality(0, -1), new Cardinality(0, 1));

        /////////////////////////////////////////
        // [0..*] <----> [0..*] /////////////////
        final EntityType entityE = createEntity("Entity_E").build();
        namespaceElements.add(entityE);

        final TransferObjectType transferEntityE = createMappedTransferObject(entityE).build();
        namespaceElements.add(transferEntityE);

        final EntityType entityF = createEntity("Entity_F").build();
        namespaceElements.add(entityF);

        final TransferObjectType transferEntityF = createMappedTransferObject(entityF).build();
        namespaceElements.add(transferEntityF);

        addBidirectionalVariation(entityE, transferEntityE, entityF, transferEntityF,
                new Cardinality(0, -1), new Cardinality(0, -1));

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(transferEntityA, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityB, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityC, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityD, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityE, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityF, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = create()
                .withName(ACCESS_POINT)
                .withOperations(
                        createDeleteAllOperation(MODEL_NAME, entityA, entityB, entityC, entityD, entityE, entityF))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, transferEntityA, CREATE, UPDATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityB, CREATE, UPDATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityC, CREATE, UPDATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityD, CREATE, UPDATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityE, CREATE, UPDATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityF, CREATE, UPDATE, DELETE))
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
        // TODO add to entity before this method
        final DataMember entity1number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(INTEGER)
                .build();
        final DataMember entity2number = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(INTEGER)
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
                .withDataType(INTEGER)
                .build());

        transferEntity2.getAttributes().add(DataMemberBuilder.create()
                .withName("number")
                .withBinding(entity2number)
                .withRequired(true)
                .withMemberType(MAPPED)
                .withDataType(INTEGER)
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
