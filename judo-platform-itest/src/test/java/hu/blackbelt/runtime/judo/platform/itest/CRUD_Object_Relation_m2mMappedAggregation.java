package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.COMPOSITION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_m2mMappedAggregation implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_m2mMappedAggregation")
    public void testCRUDObjectRelationm2mMappedAggregation() {
        // TODO refactor with [1..1] relation
        final String MODEL_NAME = "CRUD_Object_Relation_m2mMappedAggregation";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        final EntityType entityA = createEntityWithStringAttribute("Entity_A");
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final EntityType entityB = createEntityWithStringAttribute("Entity_B");
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final EntityType entityC = createEntityWithStringAttribute("Entity_C");
        entityC.setMapping(MappingBuilder.create().withTarget(entityC).build());
        namespaceElements.add(entityC);

        final OneWayRelationMember compositionToEntityA = createCompositionTo(entityA, 0, 1);
        final OneWayRelationMember compositionToEntityB = createCompositionTo(entityB, 1, 1);
        final OneWayRelationMember compositionToEntityC = createCompositionTo(entityC, 0, -1);

        final EntityType entityBase = EntityTypeBuilder.create()
                .withName("Entity_Base")
                .withRelations(asList(
                        compositionToEntityA,
                        compositionToEntityB,
                        compositionToEntityC
                ))
                .build();
        entityBase.setMapping(MappingBuilder.create().withTarget(entityBase).build());
        namespaceElements.add(entityBase);

        // ENTITIES
        /////////////////////////////////////////
        // TRANSFER ENTITIES

        final TransferObjectType transferEntityA =
                createTransferEntityWithMappedAttribute(entityA, entityA.getAttributes().stream().findFirst()
                        .orElseThrow(() -> new RuntimeException("Attribute cannot be found"))
                        .getMember());
        namespaceElements.add(transferEntityA);

        final TransferObjectType transferEntityB =
                createTransferEntityWithMappedAttribute(entityB, entityB.getAttributes().stream().findFirst()
                        .orElseThrow(() -> new RuntimeException("Attribute cannot be found"))
                        .getMember());
        namespaceElements.add(transferEntityB);

        final TransferObjectType transferEntityC =
                createTransferEntityWithMappedAttribute(entityC, entityC.getAttributes().stream().findFirst()
                        .orElseThrow(() -> new RuntimeException("Attribute cannot be found"))
                        .getMember());
        namespaceElements.add(transferEntityC);

        final TransferObjectType transferEntityBase = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityBase.getName())
                .withMapping(MappingBuilder.create().withTarget(entityBase).build())
                .withRelations(asList(
                        createMappedAggregationTo(entityA, compositionToEntityA),
                        createMappedAggregationTo(entityB, compositionToEntityB),
                        createMappedAggregationTo(entityC, compositionToEntityC)
                ))
                .build();
        namespaceElements.add(transferEntityBase);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityBase))
                .withRelations(createAccessTo(MODEL_NAME, transferEntityBase, CREATE, UPDATE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static OneWayRelationMember createCompositionTo(final EntityType target, int lower, int upper) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withLower(lower)
                .withUpper(upper)
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withMemberType(STORED)
                .withRelationKind(COMPOSITION)
                .build();
    }

    private static OneWayRelationMember createMappedAggregationTo(
            final EntityType target, final OneWayRelationMember binding) {
        return OneWayRelationMemberBuilder.create()
                .withName("transfer" + binding.getName())
                .withTarget(target)
                .withBinding(binding)
                .withLower(binding.getLower())
                .withUpper(binding.getUpper())
                .withCreateable(binding.isCreateable())
                .withUpdateable(binding.isUpdateable())
                .withDeleteable(binding.isDeleteable())
                .withMemberType(MAPPED)
                .withRelationKind(AGGREGATION)
                .build();
    }

}
