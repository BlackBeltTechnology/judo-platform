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

public class CRUD_Object_Relation_e2eComposition {

    @Test
    @DisplayName("Test CRUD_Object_Relation_e2eComposition")
    public void testCRUDObjectRelatione2eComposition() {
        final String MODEL_NAME = "CRUD_Object_Relation_e2eComposition";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(ITest.String));

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withDataType(ITest.String)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
        Entity1.setMapping(MappingBuilder.create().withTarget(Entity1).build());
        namespaceElements.add(Entity1);

        final EntityType Entity2 = EntityTypeBuilder.create()
                .withName("Entity2")
                .withAttributes(DataMemberBuilder.create()
                        .withName("stringAttr")
                        .withDataType(ITest.String)
                        .withRequired(true)
                        .withMemberType(STORED)
                        .build())
                .build();
        Entity2.setMapping(MappingBuilder.create().withTarget(Entity2).build());
        namespaceElements.add(Entity2);

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity1.getName()) + "Composition")
                                .withTarget(Entity1)
                                .withLower(0)
                                .withUpper(1)
                                .withMemberType(STORED)
                                .withRelationKind(COMPOSITION)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName(lowerFirst(Entity2.getName()) + "Compositions")
                                .withTarget(Entity2)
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
        Entity.setMapping(MappingBuilder.create().withTarget(Entity).build());
        namespaceElements.add(Entity);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + Entity.getName())
                                .withTarget(Entity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + Entity.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + Entity1.getName())
                                .withTarget(Entity1)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + Entity1.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + Entity2.getName())
                                .withTarget(Entity2)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + Entity2.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
