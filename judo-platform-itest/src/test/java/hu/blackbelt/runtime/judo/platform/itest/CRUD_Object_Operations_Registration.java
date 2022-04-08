package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.RelationKind;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.TRANSIENT;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newDataMemberBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Operations_Registration {

    private static final String MODEL_NAME = "CRUD_Object_Operations_Registration";
    private static final String REQUIRED = "required"; //non_required to required i think bc its obligatory to fill the boxes. We even need this one?

    //enums - because of the gender types
    private static final String ENUM_TYPE_NAME = "EnumType";
    private static final String ENUM_ATTRIBUTE_NAME = "storedEnum";
    private static final String DERIVED_ENUM_ATTRIBUTE_NAME = "derivedEnum";

    private static final EnumerationType ENUM_TYPE = initEnumerationType(2); //good question if this means that

    @Test
    @DisplayName("Test CRUD_Object_Operations_Registration")
    public void testCRUDObjectOperations() {

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(STRING, ENUM_TYPE)); //string? isnt this the type of the parameters we need?

        //EntityA (newUser)
        final EntityType entityA = createEntity("EntityA")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("name")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("email")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("gender")
                                .withDataType()                                             // TODO enum type
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("city")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("postalCode")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("addressLine1")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("addressLine1")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(entityA);

        final TransferObjectType EntityATO = createMappedTransferObjectWithMappedAttributes(entityA).build();
        namespaceElements.add(EntityATO);

        //EntityB (country)
        final EntityType entityB = createEntity("EntityB")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("name")
                                .withDataType(STRING)
                                .withMemberType(DERIVED)
                                .withRequired(false)
                                .withGetterExpression("self.name")
                                .build(),
                        newDataMemberBuilder()
                                .withName("code")
                                .withDataType(STRING)
                                .withMemberType(DERIVED)
                                .withRequired(false)
                                .withGetterExpression("self.code")
                                .build())
                .build();
        namespaceElements.add(entityB);

        final TransferObjectType EntityBTO = createMappedTransferObjectWithMappedAttributes(entityB).build();
        namespaceElements.add(EntityBTO);

        entityA.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("entityB")
                        .withRelationKind(RelationKind.AGGREGATION)
                        .build()
        );

        /*
        final Operation entityCEmptyAssignmentOperation = createEmptyAssignmentOperation(INSTANCE, entityB);    //operation
         */

    }
}
