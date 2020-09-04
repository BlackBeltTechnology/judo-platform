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
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_e2eDerivedAggregation implements ITest {

    private static final String MODEL_NAME = "CRUD_Object_Relation_e2eDerivedAggregation";

    @Test
    @DisplayName("Test CRUD_Object_Relation_e2eDerivedAggregation")
    public void testCRUDObjectRelatione2eDerived() {
        // TODO rework itest after JNG-1599, JNG-1600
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

        final EntityType entityBase = EntityTypeBuilder.create()
                .withName("Entity_Base")
                .withRelations(asList(
                        createDerivedAggregationTo(entityA, 0, 1),
                        createDerivedAggregationTo(entityB, 1, 1),
                        createDerivedAggregationTo(entityC, 0, -1)
                ))
                .build();
        entityBase.setMapping(MappingBuilder.create().withTarget(entityBase).build());
        namespaceElements.add(entityBase);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityBase, entityA, entityB, entityC))
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, entityBase, CREATE),
                        createAccessTo(MODEL_NAME, entityA, UPDATE),
                        createAccessTo(MODEL_NAME, entityB, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityC, UPDATE)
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
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withLower(lower)
                .withUpper(upper)
                .withMemberType(DERIVED)
                .withRelationKind(AGGREGATION)
                .withGetterExpression(
                        MODEL_NAME + "::" + target.getName() + "!filter(e | e.integerAttr > 5)" + narrowResult)
                .build();
    }

}
