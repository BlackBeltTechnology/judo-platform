package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.TwoWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TwoWayRelationMemberBuilder;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder.create;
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
        // TODO refactor with [1..1] relation
        // TODO test cascade delete
        // TODO replace thorugh -> through in collection
        final String MODEL_NAME = "CRUD_Object_Relation_bidirectional_e2eStored";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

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
                .withOperations(
                        createDeleteAllOperation(MODEL_NAME, entityA, entityB, entityC, entityD, entityE, entityF))
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, entityA, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityB, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityC, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityD, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityE, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityF, CREATE, UPDATE)
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

    @AllArgsConstructor
    protected static class Cardinality {
        protected final int lower;
        protected final int upper;
    }

    private void addBidirectionalVariation(final EntityType entity1, final EntityType entity2,
                                           final Cardinality cardinality1,
                                           final Cardinality cardinality2) {
        entity1.getAttributes().add(DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(INTEGER)
                .build());

        entity2.getAttributes().add(DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(INTEGER)
                .build());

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
    }

}
