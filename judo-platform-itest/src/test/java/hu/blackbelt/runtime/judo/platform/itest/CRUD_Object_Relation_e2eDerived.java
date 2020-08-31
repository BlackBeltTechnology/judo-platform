package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.createAccessTo;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Relation_e2eDerived implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_e2eDerived")
    public void testCRUDObjectRelatione2eDerived() {
        // TODO refactor with [1..1] relation
        final String MODEL_NAME = "CRUD_Object_Relation_e2eDerived";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withDataType(INTEGER)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("derivedRelation")
                                .withTarget(entityB)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + entityB.getName() + "!filter(e | e.number > 5)!any()")
                                .withLower(0)
                                .withUpper(1)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("derivedRelations")
                                .withTarget(entityB)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + entityB.getName() + "!filter(e | e.number > 5)")
                                .withLower(0)
                                .withUpper(-1)
                                .build()
                ))
                .build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, entityA, CREATE, UPDATE, DELETE),
                        createAccessTo(MODEL_NAME, entityB, CREATE, UPDATE, DELETE)
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }
}
