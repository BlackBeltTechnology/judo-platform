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

        final EntityType entityA = createEntityWithIntegerAttribute("Entity_A");
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final EntityType entityB = createEntityWithIntegerAttribute("Entity_B");
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final EntityType entityC = createEntityWithIntegerAttribute("Entity_C");
        entityC.setMapping(MappingBuilder.create().withTarget(entityC).build());
        namespaceElements.add(entityC);

        final OneWayRelationMember derivedAssociationToEntityA = createDerivedAggregationTo(entityA, 0, 1);
        final OneWayRelationMember derivedAssociationToEntityB = createDerivedAggregationTo(entityB, 1, 1);
        final OneWayRelationMember derivedAssociationToEntityC = createDerivedAggregationTo(entityC, 0, -1);

        final EntityType entityBase = EntityTypeBuilder.create()
                .withName("Entity_Base")
                .withRelations(asList(
                        derivedAssociationToEntityA,
                        derivedAssociationToEntityB,
                        derivedAssociationToEntityC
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
                        createMappedDerivedAggregationTo(derivedAssociationToEntityA),
                        createMappedDerivedAggregationTo(derivedAssociationToEntityB),
                        createMappedDerivedAggregationTo(derivedAssociationToEntityC)
                ))
                .build();
        namespaceElements.add(transferEntityBase);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityBase, entityA, entityB, entityC))
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, transferEntityBase, CREATE),
                        createAccessTo(MODEL_NAME, transferEntityA, UPDATE),
                        createAccessTo(MODEL_NAME, transferEntityB, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, transferEntityC, UPDATE)
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

    private static OneWayRelationMember createDerivedAggregationTo(final EntityType target, int lower, int upper) {
        final String narrowResult = upper == 1 ? "!any()" : "";
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withLower(lower)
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
