package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_m2mMappedAggregateDerivedAssociation implements ITest {

    private static final String MODEL_NAME = "CRUD_Object_Relation_m2mMappedAggregateDerivedAssociation";

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMappedAggregateDerivedAssociation")
    public void testCRUDObjectRelationm2mMappedAggregateDerivedAssociation() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A").build();
        namespaceElements.add(entityA);

        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B").build();
        namespaceElements.add(entityB);

        final OneWayRelationMember derivedAssociationToEntityA = createDerivedAggregationTo(entityA, 1);
        final OneWayRelationMember derivedAssociationToEntityB = createDerivedAggregationTo(entityB, -1);

        final EntityType entityBase = createEntity("Entity_Base")
                .withRelations(asList(
                        derivedAssociationToEntityA,
                        derivedAssociationToEntityB))
                .build();
        namespaceElements.add(entityBase);

        // ENTITIES
        /////////////////////////////////////////
        // TRANSFER ENTITIES

        final TransferObjectType transferEntityA = createMappedTransferObjectWithMappedAttributes(entityA).build();
        namespaceElements.add(transferEntityA);

        final TransferObjectType transferEntityB = createMappedTransferObjectWithMappedAttributes(entityB).build();
        namespaceElements.add(transferEntityB);

        final TransferObjectType transferEntityBase = createMappedTransferObject(entityBase)
                .withRelations(asList(
                        createMappedRelation(derivedAssociationToEntityA, transferEntityA, AGGREGATION),
                        createMappedRelation(derivedAssociationToEntityB, transferEntityB, AGGREGATION)))
                .build();
        namespaceElements.add(transferEntityBase);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(
                        createRelationDefinedAccessTo(transferEntityBase, CREATE, UPDATE),
                        createRelationDefinedAccessTo(transferEntityA, CREATE, UPDATE),
                        createRelationDefinedAccessTo(transferEntityB, CREATE, UPDATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityBase, entityA, entityB))
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

    private static OneWayRelationMember createDerivedAggregationTo(final EntityType target, int upper) {
        final String narrowResult = upper == 1 ? "!any()" : "";
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withLower(0)
                .withUpper(upper)
                .withUpdateable(true)
                .withDeleteable(true)
                .withMemberType(DERIVED)
                .withRelationKind(ASSOCIATION)
                .withGetterExpression(
                        MODEL_NAME + "::" + target.getName() + "!filter(e | e." + INTEGER_ATTRIBUTE_NAME + " > 5)" + narrowResult)
                .build();
    }

}
