package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.RelationKind;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;

public class CRUD_Object implements ITest {

    @Test
    @DisplayName("Test CRUD_Object")
    public void testCRUDObject() {
        final String MODEL_NAME = "CRUD_Object";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>();

        final EntityType entity = EntityTypeBuilder.create()
                .withName("Entity")
                .build();
        entity.setMapping(MappingBuilder.create().withTarget(entity).build());
        namespaceElements.add(entity);

        final EntityType entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .build();
        namespaceElements.add(entity1);

        final TransferObjectType TransferEntity = TransferObjectTypeBuilder.create()
                .withName("TransferEntity")
                .withMapping(MappingBuilder.create().withTarget(entity1).build())
                .build();
        namespaceElements.add(TransferEntity);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entity.getName())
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
                                .withName("accessTo" + TransferEntity.getName())
                                .withTarget(TransferEntity)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withDeleteable(true)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + TransferEntity.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements);
    }
}
