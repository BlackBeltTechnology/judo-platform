package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.COMPOSITION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.lowerFirst;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

public class CRUD_Object_Relation_e2eComposition implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_e2eComposition")
    public void testCRUDObjectRelatione2eComposition() {
        final String MODEL_NAME = "CRUD_Object_Relation_e2eComposition";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(String));

        final EntityType entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withDataType(String)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
        entity1.setMapping(MappingBuilder.create().withTarget(entity1).build());
        namespaceElements.add(entity1);

        final EntityType entity2 = EntityTypeBuilder.create()
                .withName("Entity2")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withDataType(String)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
        entity2.setMapping(MappingBuilder.create().withTarget(entity2).build());
        namespaceElements.add(entity2);

        final EntityType entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(entity1.getName()) + "Composition")
                                .withTarget(entity1)
                                .withLower(0)
                                .withUpper(1)
                                .withMemberType(STORED)
                                .withRelationKind(COMPOSITION)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(entity2.getName()) + "Compositions")
                                .withTarget(entity2)
                                .withLower(0)
                                .withUpper(-1)
                                .withMemberType(STORED)
                                .withRelationKind(COMPOSITION)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build()
                ))
                .build();
        entity.setMapping(MappingBuilder.create().withTarget(entity).build());
        namespaceElements.add(entity);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entity.getName())
                                .withTarget(entity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entity.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entity1.getName())
                                .withTarget(entity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entity1.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entity2.getName())
                                .withTarget(entity2)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entity2.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
