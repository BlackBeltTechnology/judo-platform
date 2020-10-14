package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.EnumerationMember;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Attribute implements ITest {

    private static final String TRANSFER_ATTRIBUTE_PREFIX = "transfer_";
    private static final String ENUM_TYPE_NAME = "EnumType";
    private static final String ENUM_ATTRIBUTE_NAME = "storedEnum";
    private static final String DERIVED_ENUM_ATTRIBUTE_NAME = "derivedEnum";

    private static final EnumerationType ENUM_TYPE = initEnumerationType(2);

    @Test
    @DisplayName("Test CRUD_Object_Attribute")
    public void testCRUDObjectAttribute() {
        final String MODEL_NAME = "CRUD_Object_Attribute";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(STRING, ENUM_TYPE));

        final EntityType entityA = createEntityWithStringAttribute("Entity_A")
                .withAttributes(
                        createDerivedAttribute(),
                        createEnumAttribute(),
                        createDerivedEnumAttribute())
                .build();
        namespaceElements.add(entityA);

        final EntityType entityB = createEntityWithStringAttribute("Entity_B")
                .withAttributes(
                        createDerivedAttribute(),
                        createEnumAttribute(),
                        createDerivedEnumAttribute())
                .build();
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = createMappedTransferObjectWithMappedAttributes(entityB)
                .withAttributes(createDerivedAttribute(true), createDerivedEnumAttribute(true))
                .build();
        namespaceElements.add(transferEntityB);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(
                        createRelationDefinedAccessTo(entityA, CREATE, UPDATE, DELETE),
                        createRelationDefinedAccessTo(transferEntityB, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityA, entityB))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static EnumerationType initEnumerationType(int numberOfEnumMember) {

        final EnumerationType enumerationType = EnumerationTypeBuilder.create()
                .withName(ENUM_TYPE_NAME)
                .build();
        for(int i = 1; i <= numberOfEnumMember; i++) {
            enumerationType.getMembers().add(createEnumerationMember(i));
        }
        return enumerationType;
    }

    private static DataMember createDerivedAttribute() {
        return createDerivedAttribute(false);
    }

    private static DataMember createDerivedAttribute(boolean isTransfer) {
        return DataMemberBuilder.create()
                .withName((isTransfer ? TRANSFER_ATTRIBUTE_PREFIX : "") + "derivedAttribute")
                .withMemberType(DERIVED)
                .withDataType(STRING)
                .withGetterExpression("self." + STRING_ATTRIBUTE_NAME)
                .build();
    }

    private static EnumerationMember createEnumerationMember(int ordinal) {
        return EnumerationMemberBuilder.create()
                .withName("ENUM_" + ordinal)
                .withOrdinal(ordinal)
                .build();
    }

    private static DataMember createEnumAttribute() {
        return DataMemberBuilder.create()
                .withName(ENUM_ATTRIBUTE_NAME)
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(ENUM_TYPE)
                .build();
    }

    private static DataMember createDerivedEnumAttribute() {
        return createDerivedEnumAttribute(false);
    }

    private static DataMember createDerivedEnumAttribute(boolean isTransfer) {
        return DataMemberBuilder.create()
                .withName((isTransfer ? TRANSFER_ATTRIBUTE_PREFIX : "") + DERIVED_ENUM_ATTRIBUTE_NAME)
                .withMemberType(DERIVED)
                .withDataType(ENUM_TYPE)
                .withGetterExpression("self." + ENUM_ATTRIBUTE_NAME)
                .build();
    }

}
