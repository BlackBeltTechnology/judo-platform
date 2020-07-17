package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;
import java.util.Arrays;

import static hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject.build;

public class CRUD_Object_Attribute implements TestObject {
    private static final String MODEL_NAME = "CRUD_Object_Attribute";

    @Override
    public void buildEsmModel() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>();

        final StringType String = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
        namespaceElements.add(String);

        /* Member type

        |-------------|--------|--------|---------|-----------|
        |     \\\     | STORED | MAPPED | DERIVED | TRANSIENT |
        |-------------|--------|--------|---------|-----------|
        | ENTITY      |   x    |        |    x    |           |
        |-------------|--------|--------|---------|-----------|
        | MAPPED TO   |        |   x    |    x    |     x     |
        |-------------|--------|--------|---------|-----------|
        | UNMAPPED TO |        |        |    x    |     x     |
        |-------------|--------|--------|---------|-----------|

        Member type */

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
                                .build(),
                        DataMemberBuilder.create()
                                .withName("transientAttribute") // todo postman, note: attribute cannot be seen on rest api
                                .withDataType(String)
                                .withRequired(false)
                                .withMemberType(MemberType.TRANSIENT)
                                .build()
                ))
                .build();
        namespaceElements.add(TransferEntity);

        final TransferObjectType accesspoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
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
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accesspoint);

        build(MODEL_NAME, namespaceElements);
    }
}
