package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.TwoWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TwoWayRelationMemberBuilder;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.CRUD_Object_Relation_bidirectional_e2eStored.Cardinality.createCardinality;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_bidirectional_e2eStored implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_bidirectional_e2eStored")
    public void testCRUDObjectRelationBidirectionale2eStored() {
        // IN PROGRESS TODO refactor with [1..1] relation
        // TODO test cascade delete
        final String MODEL_NAME = "CRUD_Object_Relation_bidirectional_e2eStored";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        // [0..1] <---> [0..1]
        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A");
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);
        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B");
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);
        addBidirectionalVariation(entityA, entityB, createCardinality(0, 1), createCardinality(0, 1));

        // [0..1] <---> [1..1]
        final EntityType entityC = createEntityWithIntegerAttribute("Entity_C");
        entityC.setMapping(MappingBuilder.create().withTarget(entityC).build());
        namespaceElements.add(entityC);
        final EntityType entityD = createEntityWithIntegerAttribute("Entity_D");
        entityD.setMapping(MappingBuilder.create().withTarget(entityD).build());
        namespaceElements.add(entityD);
        addBidirectionalVariation(entityC, entityD, createCardinality(0, 1), createCardinality(1, 1));

        // [0..1] <---> [0..*]
        final EntityType entityE = createEntityWithIntegerAttribute("Entity_E");
        entityE.setMapping(MappingBuilder.create().withTarget(entityE).build());
        namespaceElements.add(entityE);
        final EntityType entityF = createEntityWithIntegerAttribute("Entity_F");
        entityF.setMapping(MappingBuilder.create().withTarget(entityF).build());
        namespaceElements.add(entityF);
        addBidirectionalVariation(entityE, entityF, createCardinality(0, 1), createCardinality(0, -1));

        // [1..1] <---> [0..*]
        final EntityType entityG = createEntityWithIntegerAttribute("Entity_G");
        entityG.setMapping(MappingBuilder.create().withTarget(entityG).build());
        namespaceElements.add(entityG);
        final EntityType entityH = createEntityWithIntegerAttribute("Entity_H");
        entityH.setMapping(MappingBuilder.create().withTarget(entityH).build());
        namespaceElements.add(entityH);
        addBidirectionalVariation(entityG, entityH, createCardinality(1, 1), createCardinality(0, -1));

        // [0..*] <---> [0..*]
        final EntityType entityI = createEntityWithIntegerAttribute("Entity_I");
        entityI.setMapping(MappingBuilder.create().withTarget(entityI).build());
        namespaceElements.add(entityI);
        final EntityType entityJ = createEntityWithIntegerAttribute("Entity_J");
        entityJ.setMapping(MappingBuilder.create().withTarget(entityJ).build());
        namespaceElements.add(entityJ);
        addBidirectionalVariation(entityI, entityJ, createCardinality(0, -1), createCardinality(0, -1));

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(
                        createDeleteAllOperation(MODEL_NAME,
                                entityA, entityB, entityC, entityD, entityE, entityF,
                                entityG, entityH, entityI))
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, entityA, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityB, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityC, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityD, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityE, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityF, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityG, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityH, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityI, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityJ, CREATE, UPDATE)
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

    @AllArgsConstructor
    protected static class Cardinality {
        protected final int lower;
        protected final int upper;

        protected static Cardinality createCardinality(int lower, int upper) {
            return new Cardinality(lower, upper);
        }
    }

    private void addBidirectionalVariation(final EntityType entity1, final EntityType entity2,
                                           final Cardinality cardinality1,
                                           final Cardinality cardinality2) {
        final TwoWayRelationMember toEntity1 = TwoWayRelationMemberBuilder.create()
                .withName(toLowerFirst(entity1.getName()))
                .withTarget(entity1)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withLower(cardinality1.lower)
                .withUpper(cardinality1.upper)
                // TODO .withReverseCascadeDelete(cardinality1.upper == 1)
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
                // TODO .withReverseCascadeDelete(cardinality2.upper == 1)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .withPartner(toEntity1)
                .build();
        toEntity1.setPartner(toEntity2);

        entity1.getRelations().add(toEntity2);
        entity2.getRelations().add(toEntity1);
    }

}
