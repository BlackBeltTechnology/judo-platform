package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.RelationKind;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.HUMAN;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newDataMemberBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Operations_Registration {

    private static final String MODEL_NAME = "CRUD_Object_Operations_Registration";

    private static final String ENUM_TYPE_NAME = "GenderType";


    @Test
    @DisplayName("Test CRUD_Object_Operations_Registration")
    public void testSimpleOperationRegistration() {

        final EnumerationType Gender = initEnumerationType();
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(STRING, Gender));

        final EntityType user = createEntity("User")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("name")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("email")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("gender")
                                .withDataType(Gender)
                                .withMemberType(STORED)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("city")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("postalCode")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("addressLine1")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(true)
                                .build(),
                        newDataMemberBuilder()
                                .withName("addressLine2")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(user);


        final EntityType countryEntity = createEntity("country")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("name")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build(),
                        newDataMemberBuilder()
                                .withName("code")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(countryEntity);

        //EntityC (registrationTemplate)
        final EntityType registrationEntity = createEntity("registration")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("registrationWelcomeText")
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .withRequired(false)
                                .build())
                .build();
        namespaceElements.add(registrationEntity);


        final ActorType registrationActor = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(HUMAN)
                .withAccesses(createRelationDefinedAccessTo(user, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(registrationActor);

        user.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("countryEntity")
                        .withLower(1)
                        .withUpper(1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withRelationKind(RelationKind.ASSOCIATION)
                        .withMemberType(MemberType.STORED)
                        .withTarget(countryEntity)
                        .build()
        );

        build(MODEL_NAME, namespaceElements, log);
    }

    private static EnumerationType initEnumerationType() {

        return EnumerationTypeBuilder.create()
                .withName(ENUM_TYPE_NAME)
                .withMembers(
                        EnumerationMemberBuilder.create()
                                .withName("Male")
                                .withOrdinal(1)
                                .build(),
                        EnumerationMemberBuilder.create()
                                .withName("Female")
                                .withOrdinal(2)
                                .build())
                .build();
    }

}
