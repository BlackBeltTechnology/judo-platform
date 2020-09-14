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

import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_m2mMappedDerivedAggregation implements ITest {

    private static final String MODEL_NAME = "CRUD_Object_Relation_m2mMappedDerivedAggregation";

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMappedDerivedAggregation")
    public void testCRUDObjectRelationm2mMappedDerivedAssociation() {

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

        final TransferObjectType transferEntityA =
                createMappedTransferObjectWithMappedAttribute(entityA, entityA.getAttributes().stream().findFirst()
                        .orElseThrow(() -> new RuntimeException("Attribute cannot be found"))
                        .getMember()).build();
        namespaceElements.add(transferEntityA);

        final TransferObjectType transferEntityB =
                createMappedTransferObjectWithMappedAttribute(entityB, entityB.getAttributes().stream().findFirst()
                        .orElseThrow(() -> new RuntimeException("Attribute cannot be found"))
                        .getMember()).build();
        namespaceElements.add(transferEntityB);

        final TransferObjectType transferEntityBase = createMappedTransferObject(entityBase)
                .withRelations(asList(
                        createMappedDerivedAggregationTo(derivedAssociationToEntityA),
                        createMappedDerivedAggregationTo(derivedAssociationToEntityB)))
                .build();
        namespaceElements.add(transferEntityBase);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(transferEntityBase, CREATE),
                        createRelationDefinedAccessTo(transferEntityA, UPDATE),
                        createRelationDefinedAccessTo(transferEntityB, UPDATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityBase, entityA, entityB))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, transferEntityBase, CREATE),
                        createAccessTo(MODEL_NAME, transferEntityA, UPDATE),
                        createAccessTo(MODEL_NAME, transferEntityB, UPDATE))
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
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withMemberType(DERIVED)
                .withRelationKind(AGGREGATION)
                .withGetterExpression(
                        MODEL_NAME + "::" + target.getName() + "!filter(e | e.integerAttr > 5)" + narrowResult)
                .build();
    }

    private static OneWayRelationMember createMappedDerivedAggregationTo(final OneWayRelationMember binding) {
        return OneWayRelationMemberBuilder.create()
                .withName("transfer" + binding.getName())
                .withTarget(binding.getTarget())
                .withBinding(binding)
                .withLower(binding.getLower())
                .withUpper(binding.getUpper())
                .withCreateable(binding.isCreateable())
                .withUpdateable(binding.isUpdateable())
                .withDeleteable(binding.isDeleteable())
                .withMemberType(MAPPED)
                .withRelationKind(AGGREGATION)
                .withGetterExpression(binding.getGetterExpression())
                .build();
    }

}
