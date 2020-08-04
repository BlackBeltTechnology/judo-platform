package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static java.util.Collections.singletonList;

public class CRUD_Object_Attribute implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Attribute")
    public void testCRUDObjectAttribute() {
        // TODO check if error occurs when "leaving" mandatory field empty on creation
        final String MODEL_NAME = "CRUD_Object_Attribute";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(String));

        final EntityType entity = EntityTypeBuilder.create()
                .withName("Entity")
                .withAttributes(Arrays.asList(
                        DataMemberBuilder.create()
                                .withName("storedAttribute")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(String)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedAttribute")
                                .withMemberType(DERIVED)
                                .withDataType(String)
                                .withGetterExpression("self.storedAttribute")
                                .build()
                ))
                .build();
        entity.setMapping(MappingBuilder.create().withTarget(entity).build());
        namespaceElements.add(entity);

        final DataMember derivedAttribute = DataMemberBuilder.create()
                .withName("derivedAttribute")
                .withMemberType(DERIVED)
                .withDataType(String)
                .withGetterExpression("self.storedAttribute")
                .build();

        final DataMember storedAttribute = DataMemberBuilder.create()
                .withName("storedAttribute")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(String)
                .build();

        final EntityType entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .withAttributes(Arrays.asList(
                        derivedAttribute,
                        storedAttribute
                ))
                .build();
        namespaceElements.add(entity1);

        final TransferObjectType transferEntity = TransferObjectTypeBuilder.create()
                .withName("TransferEntity")
                .withMapping(MappingBuilder.create().withTarget(entity1).build())
                .withAttributes(Arrays.asList(
                        DataMemberBuilder.create()
                                .withName(derivedAttribute.getName())
                                .withMemberType(MAPPED)
                                .withDataType(String)
                                .withBinding(derivedAttribute)
                                .withGetterExpression(entity1.getName() + "." + derivedAttribute.getName())
                                .build(),
                        DataMemberBuilder.create()
                                .withName("mapped_" + storedAttribute.getName())
                                .withRequired(true)
                                .withMemberType(MAPPED)
                                .withDataType(String)
                                .withBinding(storedAttribute)
                                .withGetterExpression(entity1.getName() + "." + storedAttribute.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(transferEntity);

        final TransferObjectType accesspoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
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
                                .withName("accessTo" + transferEntity.getName())
                                .withTarget(transferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accesspoint);

        build(MODEL_NAME, namespaceElements);
    }
}
