package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.type.BooleanType;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccesspointBuilders.newActorTypeBuilder;
import static hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccesspointBuilders.newClaimBuilder;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;

import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.*;
import static hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_AccessValidation {
    public static final String MODEL_NAME = "CRUD_Object_AccessValidation";
    public static final String NAME = "name";
    public static final String GENDER = "gender";
    public static final String GENDERDERIVED = "genderDerived";
    public static final String CLASS = "class";

    public static final String DTO_PACKAGE = MODEL_NAME + "._default_transferobjecttypes";

    @Test
    @DisplayName("Test CRUD_Object_AccessValidation")
    void testCRUDObjectAccessValidation() {
        final StringType stringType = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        final NumericType integerType = newNumericTypeBuilder().withName("Integer").withPrecision(9).withScale(0).build();
        final BooleanType booleanType = newBooleanTypeBuilder().withName("Boolean").build();

        final EnumerationType genderType = newEnumerationTypeBuilder().withName("Gender").withMembers(
                newEnumerationMemberBuilder().withName("MALE").withOrdinal(0).build(),
                newEnumerationMemberBuilder().withName("FEMALE").withOrdinal(1).build()
        ).build();

        final DataMember name = newDataMemberBuilder()
                .withName(NAME)
                .withDataType(stringType)
                .withMemberType(MemberType.STORED)
                .build();

        final DataMember gender = newDataMemberBuilder()
                .withName(GENDER)
                .withDataType(genderType)
                .withMemberType(MemberType.STORED)
                .build();

        final EntityType person = newEntityTypeBuilder()
                .withName("Person")
                .withAttributes(name)
                .withAttributes(gender)
                .build();
        useEntityType(person)
                .withMapping(newMappingBuilder().withTarget(person).build())
                .build();

        final TransferObjectType personTransfer = newTransferObjectTypeBuilder()
                .withMapping(newMappingBuilder().withTarget(person).build())
                .withName("PersonTransfer")
                .withAttributes(newDataMemberBuilder()
                        .withName(NAME)
                        .withMemberType(MemberType.MAPPED)
                        .withDataType(stringType)
                        .withBinding(name)
                        .build())
                .withAttributes(newDataMemberBuilder()
                        .withName(GENDERDERIVED)
                        .withMemberType(MemberType.DERIVED)
                        .withDataType(genderType)
                        .withGetterExpression("(self.gender)")
                        .build())
                .build();

        final ActorType actorType = ActorTypeBuilder.create()
                .withName("Actor")
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(personTransfer,
                        MODEL_NAME + "::Person!filter(e | e." + GENDER + " == 1)"))
                .build();

        final List<NamespaceElement> namespaceElements = new ArrayList<>(asList(
                stringType, integerType, booleanType, genderType, person, personTransfer));

        build(MODEL_NAME, namespaceElements, log);
    }
}
