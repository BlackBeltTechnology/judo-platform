package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static java.util.Collections.singletonList;

public class CRUD_Object_Attribute implements ITest {
    private static final String MODEL_NAME = "CRUD_Object_Attribute";

    @Test
    @DisplayName("Test CRUD_Object_Attribute")
    public void testCRUDObjectAttribute() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(String));

        final EntityType Entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withAttributes(Arrays.asList(
                        DataMemberBuilder.create()
                                .withName("storedAttribute")
                                .withRequired(true)
                                .withDataType(String)
                                .withMemberType(MemberType.STORED)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedAttribute")
                                .withDataType(String)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression("self.storedAttribute")
                                .build()
                ))
                .build();
        Entity.setMapping(MappingBuilder.create().withTarget(Entity).build());
        namespaceElements.add(Entity);

        final DataMember derivedAttribute = DataMemberBuilder.create()
                .withName("derivedAttribute")
                .withDataType(String)
                .withMemberType(MemberType.DERIVED)
                .withGetterExpression("self.storedAttribute")
                .build();

        final DataMember storedAttribute = DataMemberBuilder.create()
                .withName("storedAttribute")
                .withDataType(String)
                .withRequired(true)
                .withMemberType(MemberType.STORED)
                .build();

        final EntityType Entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(Arrays.asList(
                        derivedAttribute,
                        storedAttribute
                ))
                .build();
        namespaceElements.add(Entity1);

        final TransferObjectType TransferEntity = TransferObjectTypeBuilder.create()
                .withName("TransferEntity")
                .withMapping(MappingBuilder.create().withTarget(Entity1).build())
                .withAttributes(Arrays.asList(
                        DataMemberBuilder.create()
                                .withName(derivedAttribute.getName())
                                .withDataType(String)
                                .withMemberType(MemberType.MAPPED)
                                .withBinding(derivedAttribute)
                                .withGetterExpression(Entity1.getName() + "." + derivedAttribute.getName())
                                .build(),
                        DataMemberBuilder.create()
                                .withName("mapped_" + storedAttribute.getName())
                                .withDataType(String)
                                .withRequired(true)
                                .withMemberType(MemberType.MAPPED)
                                .withBinding(storedAttribute)
                                .withGetterExpression(Entity1.getName() + "." + storedAttribute.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(TransferEntity);

        final TransferObjectType accesspoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + Entity.getName())
                                .withTarget(Entity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + Entity.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accesspoint);

        build(MODEL_NAME, namespaceElements);
    }
}
