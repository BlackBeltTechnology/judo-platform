package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.RelationKind;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;
import java.util.Arrays;

public class CRUD_Object_Attribute implements TestObject {
    private static final String MODEL_NAME = "CRUD_Object_Attribute";

    @Override
    public void buildEsmModel() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>();

        final StringType stringType = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
        namespaceElements.add(stringType);

        // kind: STORED     MAPPED      DERIVED     TRANSIENT
        //       entity     mapped to   entity      entity
        //                              mapped to   mapped to

        final EntityType entityType = EntityTypeBuilder.create()
                .withName("Entity")
                .withAttributes(Arrays.asList(
                        DataMemberBuilder.create()
                                .withName("storedAttribute")
                                .withRequired(true)
                                .withDataType(stringType)
                                .withMemberType(MemberType.STORED)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedAttribute")
                                .withDataType(stringType)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression("self.storedAttribute")
                                .build()//,
//                        DataMemberBuilder.create() todo new in esm
//                                .withName("transientAttribute")
//                                .withDataType(stringType)
//                                .withMemberType(MemberType.TRANSIENT)
//                                .withGetterExpression("self.storedAttribute")
//                                .build()
                ))
                .build();
        entityType.setMapping(MappingBuilder.create().withTarget(entityType).build());
        namespaceElements.add(entityType);

        final EntityType entityType1 = EntityTypeBuilder.use(entityType)
                .withName("Entity1")
                .build();
        namespaceElements.add(entityType1);

        final TransferObjectType transferEntity = TransferObjectTypeBuilder.create()
                .withName("TransferEntity")
                .withMapping(MappingBuilder.create().withTarget(entityType1).build())
                .withAttributes(Arrays.asList(
//                        DataMemberBuilder.create() todo new in esm
//                                .withName("storedAttribute")
//                                .withRequired(true)
//                                .withDataType(stringType)
//                                .withMemberType(MemberType.MAPPED)
//                                .build(),
//                        DataMemberBuilder.create() todo once mapped is alive
//                                .withName("derivedAttribute")
//                                .withDataType(stringType)
//                                .withMemberType(MemberType.DERIVED)
//                                .withGetterExpression("self.storedAttribute")
//                                .build()//,
//                        DataMemberBuilder.create() todo new in esm
//                                .withName("transientAttribute")
//                                .withDataType(stringType)
//                                .withMemberType(MemberType.TRANSIENT)
//                                .withGetterExpression("self.storedAttribute")
//                                .build()
                        DataMemberBuilder.create()
                                .withName("derivedAttribute")
                                .withDataType(stringType)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression("'apple'")
                                .build()
                ))
                .build();
        namespaceElements.add(transferEntity);

        final TransferObjectType accesspoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity")
                                .withTarget(entityType)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + entityType.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToTransferEntity")
                                .withTarget(transferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withMemberType(MemberType.DERIVED)
                                .withGetterExpression(MODEL_NAME + "::" + transferEntity.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accesspoint);

        final Model model = ModelBuilder.create()
                .withName(MODEL_NAME)
                .withElements(namespaceElements)
                .build();

        final EsmModel esmModel = EsmModel.buildEsmModel()
                .name(MODEL_NAME)
                .build();
        esmModel.addContent(model);

        TestObject.saveEsmModel(esmModel);
    }
}
