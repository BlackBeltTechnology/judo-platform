package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilders;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationMemberBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.EnumerationTypeBuilder;
import hu.blackbelt.judo.meta.esm.ui.TransferObjectForm;
import hu.blackbelt.judo.meta.esm.ui.util.builder.UiBuilders;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.HUMAN;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.*;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newDataMemberBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.IOParameter.OUTPUT;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.createMandatoryAttribute;
import static java.lang.String.format;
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

        final TransferObjectType newUserTO = TransferObjectTypeBuilder.create()
                .withName("NewUserTO")
                .withAttributes(
                        DataMemberBuilder.create()
                                .withName("name")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("email")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("gender")
                                .withDataType(Gender)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("city")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("postalCode")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("addressLine1")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(true)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("addressLine2")
                                .withDataType(STRING)
                                .withMemberType(TRANSIENT)
                                .withRequired(false)
                                .build())
                .withTable(UiBuilders.newTransferObjectTableBuilder()
                        .withName("table")
                        .build())
                .withForm(UiBuilders.newTransferObjectFormBuilder()
                        .withName("form")
                        .build())
                .build();
        namespaceElements.add(newUserTO);

        final EntityType country = createEntity("Country")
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
        namespaceElements.add(country);

        final TransferObjectType countryTO = TransferObjectTypeBuilder.create()
                .withName("CountryTO")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("name")
                                .withDataType(STRING)
                                .withMemberType(DERIVED)
                                .withGetterExpression("self.name")
                                .withRequired(false)
                                .build(),
                        newDataMemberBuilder()
                                .withName("code")
                                .withDataType(STRING)
                                .withMemberType(DERIVED)
                                .withGetterExpression("self.code")
                                .withRequired(false)
                                .build())
                .withMapping(MappingBuilder.create().withTarget(country).build())
                .build();
        namespaceElements.add(countryTO);

        final DataMember registrationWelcomeText = newDataMemberBuilder()
                .withName("registrationWelcomeText")
                .withDataType(STRING)
                .withMemberType(STORED)
                .withRequired(false)
                .build();

        final EntityType registration = createEntity("Registration")
                .withOperations(
                        OperationBuilders.newOperationBuilder()
                                .withName("initRegistrationTemplate")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INITIALIZER)
                                .withBody(String.format("if (%1$s::Registration!count() == 0){\n" +
                                        "\tnew %1$s::Registration(registrationWelcomeText =" +
                                        " \"This is a simple registration. Only name and email required.\")\n" +
                                        "}", MODEL_NAME))
                                .build())
                .withAttributes(registrationWelcomeText)
                .build();
        namespaceElements.add(registration);

        final TransferObjectType registrationTO = TransferObjectTypeBuilder.create()
                .withName("RegistrationTO")
                .withOperations(
                        OperationBuilders.newOperationBuilder()
                                .withName("registration")
                                .withBinding("Registration")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withInput(ParameterBuilder.create()
                                        .withTarget(newUserTO)
                                        .withName("input")
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody(String.format("if (%1$s::User!filter(c | c.email == input.email)!empty()) {\n" +
                                        "\tvar %1$s::User customer = new %1$s::User(\n" +
                                        "\t\tname = input.name, \n" +
                                        "\t\temail = input.email,\n" +
                                        "\t\tgender = input.gender,\n" +
                                        "\t\tcity = input.city,\n" +
                                        "\t\tcountry = mutable input.country,\n" +
                                        "\t\tpostalCode = input.postalCode,\n" +
                                        "\t\taddressLine1 = input.addressLine1);\n" +
                                        "}", MODEL_NAME))
                                .build())
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("registrationWelcomeTextTO")
                                .withMemberType(MemberType.MAPPED)
                                .withDataType(STRING)
                                .withBinding(registrationWelcomeText)
                                .withRequired(false)
                                .build())
                .withMapping(MappingBuilder.create().withTarget(registration).build())
                .build();
        namespaceElements.add(registrationTO);

        final ActorType registrationActor = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(HUMAN)
                .withAccesses(createRelationDefinedAccessTo(registrationTO, CREATE, UPDATE, DELETE))
                .build();
        namespaceElements.add(registrationActor);

        user.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("country")
                        .withLower(1)
                        .withUpper(1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withRelationKind(RelationKind.ASSOCIATION)
                        .withMemberType(MemberType.STORED)
                        .withTarget(country)
                        .build()
        );

        newUserTO.getRelations().add(
                OneWayRelationMemberBuilder.create().withName("country")
                        .withLower(1)
                        .withUpper(1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withRelationKind(RelationKind.AGGREGATION)
                        .withMemberType(MemberType.TRANSIENT)
                        .withTarget(countryTO)
                        .withDefaultExpression(MODEL_NAME + "::Country!filter(c | c.code == \"HU\")!any()")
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
