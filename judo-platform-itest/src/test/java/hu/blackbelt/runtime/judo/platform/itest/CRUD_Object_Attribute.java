package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Attribute implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Attribute")
    public void testCRUDObjectAttribute() {
        final String MODEL_NAME = "CRUD_Object_Attribute";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        final EntityType entityA = createEntity("Entity_A")
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("storedAttribute")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedAttribute")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.storedAttribute")
                                .build()))
                .build();
        namespaceElements.add(entityA);

        final DataMember derivedAttribute = DataMemberBuilder.create()
                .withName("derivedAttribute")
                .withMemberType(DERIVED)
                .withDataType(STRING)
                .withGetterExpression("self.storedAttribute")
                .build();

        final DataMember storedAttribute = DataMemberBuilder.create()
                .withName("storedAttribute")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(STRING)
                .build();

        final EntityType entityB = createEntity("Entity_B").build();
        entityB.getAttributes().addAll(asList(
                derivedAttribute,
                storedAttribute));
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = createMappedTransferObject(entityB)
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("mapped_" + derivedAttribute.getName())
                                .withBinding(derivedAttribute)
                                .withMemberType(MAPPED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("mapped_" + storedAttribute.getName())
                                .withBinding(storedAttribute)
                                .withRequired(true)
                                .withMemberType(MAPPED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedAttribute")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self." + storedAttribute.getName())
                                .build()))
                .build();
        namespaceElements.add(transferEntityB);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(entityA, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityB, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, entityA, CREATE, UPDATE, DELETE),
                        createAccessTo(MODEL_NAME, transferEntityB, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }
}
