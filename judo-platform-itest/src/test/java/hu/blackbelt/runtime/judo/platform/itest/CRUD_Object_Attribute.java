package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Attribute implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Attribute")
    public void testCRUDObjectAttribute() {
        // TODO add enums as attributes, too
        final String MODEL_NAME = "CRUD_Object_Attribute";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(String));

        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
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
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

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

        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(Arrays.asList(
                        derivedAttribute,
                        storedAttribute
                ))
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        final TransferObjectType transferEntity_B = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityB.getName())
                .withMapping(MappingBuilder.create().withTarget(entityB).build())
                .withAttributes(Arrays.asList(
                        DataMemberBuilder.create()
                                .withName("mapped_" + derivedAttribute.getName())
                                .withBinding(derivedAttribute)
                                .withMemberType(MAPPED)
                                .withDataType(String)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("mapped_" + storedAttribute.getName())
                                .withBinding(storedAttribute)
                                .withRequired(true)
                                .withMemberType(MAPPED)
                                .withDataType(String)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedAttribute")
                                .withMemberType(DERIVED)
                                .withDataType(String)
                                .withGetterExpression("self." + storedAttribute.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(transferEntity_B);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityA.getName())
                                .withTarget(entityA)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityA.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntity_B.getName())
                                .withTarget(transferEntity_B)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withDeleteable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntity_B.getMapping().getTarget().getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }
}
