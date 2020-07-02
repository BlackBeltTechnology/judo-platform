package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.structure.Class;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;
import java.util.Arrays;

public class CRUD_Object implements TestObject {
    private static final String MODEL_NAME = "CRUD_Object";

    @Override
    public void buildEsmModel() {
        final ArrayList<Class> classes = new ArrayList<>();

        final EsmModel esmModel = EsmModel.buildEsmModel()
                .name(MODEL_NAME)
                .build();

        final EntityType entity = EntityTypeBuilder.create()
                .withName("Entity")
                .build();
        entity.setMapping(MappingBuilder.create().withTarget(entity).build());
        classes.add(entity);

        final EntityType entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .build();
        classes.add(entity1);

        final TransferObjectType transferEntity = TransferObjectTypeBuilder.create()
                .withName("TransferEntity")
                .withMapping(MappingBuilder.create().withTarget(entity1).build())
                .build();
        classes.add(transferEntity);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESSPOINT_NAME)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity")
                                .withTarget(entity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withDeleteable(true)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entity.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToTransferEntity")
                                .withTarget(transferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withDeleteable(true)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + transferEntity.getName())
                                .build()
                ))
                .build();
        classes.add(accessPoint);

        final Model model = ModelBuilder.create()
                .withName(MODEL_NAME)
                .withElements(classes)
                .build();

        esmModel.addContent(model);

        TestObject.saveEsmModel(esmModel);

    }
}
