package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.RelationKind;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.EnumerationMember;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.HUMAN;
import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newDataMemberBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.CRUD_Object_Attribute.initEnumerationType;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Operations_Registration {

    private static final String MODEL_NAME = "CRUD_Object_Operations_Registration";
    private static final String REQUIRED = "required"; //non_required to required i think bc its obligatory to fill the boxes. We even need this one?

    //enums - because of the gender types ~ taken from CRUD_Object_Attribute
    private static final String ENUM_TYPE_NAME = "GenderType";
    //private static final String ENUM_ATTRIBUTE_NAME = "storedEnum"; //how do i know this?
    //private static final String DERIVED_ENUM_ATTRIBUTE_NAME = "derivedEnum"; //same as above

    private static final EnumerationType Gender = initEnumerationType(2);

    @Test
    @DisplayName("Test CRUD_Object_Operations_Registration")
    public void testCRUDObjectOperations() {

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(STRING, Gender));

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
                                .withDataType(Gender)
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
                                .withName("addressLine2")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(entityA);

        final TransferObjectType EntityATO = createMappedTransferObjectWithMappedAttributes(entityA).build();   //newUser entity to TO
        namespaceElements.add(EntityATO);   //newUserTO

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

        final TransferObjectType EntityBTO = createMappedTransferObjectWithMappedAttributes(entityB).build();   //country entity to TO
        namespaceElements.add(EntityBTO);   //countryTO

        //EntityC (registrationTemplate)
        final EntityType entityC = createEntity("EntityC")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("registrationWelcomeText")
                                .withDataType(STRING)   //we need text. not string. in architect -> typeCD i didn't find text Type
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(entityC);

        final TransferObjectType EntityCTO = createMappedTransferObjectWithMappedAttributes(entityC).build();   //registrationTemplate entity to TO
        namespaceElements.add(EntityCTO);   //registrationDashboardTO

        final ActorType actorType = ActorTypeBuilder.create()   //the registration actor itself
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(HUMAN)
                .withAccesses(createRelationDefinedAccessTo(EntityATO, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(actorType);

        entityA.getRelations().add(                                             //association between newUser entity and country entity
                OneWayRelationMemberBuilder.create().withName("entityB")
                        .withRelationKind(RelationKind.ASSOCIATION)
                        .build()
        );

        EntityATO.getRelations().add(                                             //aggregation between NewUserTO and CountryTO
                OneWayRelationMemberBuilder.create().withName("EntityBTO")
                        .withRelationKind(RelationKind.AGGREGATION)
                        .build()
        );
    }
    private static EnumerationType initEnumerationType(int numberOfEnumMember) {

        final EnumerationType enumerationType = EnumerationTypeBuilder.create()
                .withName(ENUM_TYPE_NAME)
                .build();
        for (int i = 1; i <= numberOfEnumMember; i++) {
            enumerationType.getMembers().add(createEnumerationMember(i));
        }
        return enumerationType;
    }

    private static EnumerationMember createEnumerationMember(int ordinal) {     //i need 2 types of enum. How can I add this?
        return EnumerationMemberBuilder.create()
                .withName("Male" + ordinal)
                .withOrdinal(ordinal)
                .build();
        EnumerationMemberBuilder.create()
                .withName("Female" + ordinal)
                .withOrdinal(ordinal)
                .build()

    }

}
