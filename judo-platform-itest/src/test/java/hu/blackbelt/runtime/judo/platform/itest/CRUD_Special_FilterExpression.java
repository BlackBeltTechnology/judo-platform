package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorKind;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.ClaimType;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilders;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.type.BooleanType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccesspointBuilders.newActorTypeBuilder;
import static hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccesspointBuilders.newClaimBuilder;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.*;
import static hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders.newBooleanTypeBuilder;
import static hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders.newStringTypeBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Special_FilterExpression {
    private static final String MODEL_NAME = "CRUD_Special_FilterExpression";

    @Test
    void testFilterExpression() {
        final StringType stringType = newStringTypeBuilder().withName("stringType").withMaxLength(255).build();
        final BooleanType booleanType = newBooleanTypeBuilder().withName("booleanType").build();

        final DataMember email = newDataMemberBuilder()
                .withName("email")
                .withRequired(true)
                .withIdentifier(true)
                .withMemberType(MemberType.STORED)
                .withDataType(stringType)
                .build();

        final DataMember active = newDataMemberBuilder()
                .withName("active")
                .withRequired(true)
                .withMemberType(MemberType.STORED)
                .withDataType(booleanType)
                .build();

        final DataMember email1 = newDataMemberBuilder()
                .withName("email")
                .withRequired(true)
                .withMemberType(MemberType.MAPPED)
                .withDataType(stringType)
                .withBinding(email)
                .build();

        final DataMember active1 = newDataMemberBuilder()
                .withName("active")
                .withRequired(true)
                .withMemberType(MemberType.MAPPED)
                .withDataType(booleanType)
                .withBinding(active)
                .build();

        final DataMember email2 = newDataMemberBuilder()
                .withName("email")
                .withRequired(true)
                .withMemberType(MemberType.MAPPED)
                .withDataType(stringType)
                .withBinding(email)
                .build();

        final DataMember active2 = newDataMemberBuilder()
                .withName("active")
                .withRequired(true)
                .withMemberType(MemberType.MAPPED)
                .withDataType(booleanType)
                .withBinding(active)
                .build();

        final EntityType employee = newEntityTypeBuilder()
                .withName("Employee")
                .withAbstract_(true)
                .withAttributes(email, active)
                .build();
        employee.setMappedEntity(employee);

        final EntityType adminEmployee = newEntityTypeBuilder()
                .withName("AdminEmployee")
                .withAbstract_(true)
                .build();
        adminEmployee.setMappedEntity(adminEmployee);
        adminEmployee.addGeneralization(employee);

        final EntityType userEmployee = newEntityTypeBuilder()
                .withName("UserEmployee")
                .withAbstract_(true)
                .build();
        userEmployee.setMappedEntity(userEmployee);
        userEmployee.addGeneralization(employee);

        final TransferObjectType user = newTransferObjectTypeBuilder()
                .withName("User")
                .withAttributes(email1, active1)
                .build();
        user.setMappedEntity(userEmployee);

        final TransferObjectType admin = newTransferObjectTypeBuilder()
                .withName("Admin")
                .withAttributes(email2, active2)
                .withOperations(
                        OperationBuilders.newOperationBuilder()
                                .withName("init")
                                .withBinding("")
                                .withInitializer(true)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withBody("" +
                                                  "var CRUD_Special_FilterExpression::Admin test_admin = new CRUD_Special_FilterExpression::Admin(email = 'test.admin@example.com', active = true);\n" +
                                                  "var CRUD_Special_FilterExpression::User test_user = new CRUD_Special_FilterExpression::User(email = 'test.user@example.com', active = true);\n" +
                                                  "var CRUD_Special_FilterExpression::User test_user2 = new CRUD_Special_FilterExpression::User(email = 'test.user2@example.com', active = false);\n")
                                .build())
                .build();
        admin.setMappedEntity(adminEmployee);

        final EntityType t_shirt = createEntity("T_shirt")
                .withAttributes(createMandatoryAttribute("t_shirtTitle", stringType))
                .build();

        final ActorType adminActor = newActorTypeBuilder()
                .withName("AdminActor")
                .withPrincipal(admin)
                .withKind(ActorKind.HUMAN)
                .withAnonymous(false)
                .withManaged(true)
                .withClaims(newClaimBuilder().withAttribute(email2).withClaimType(ClaimType.EMAIL).build())
                .withRealm("sandbox")
                .withAccesses(createRelationDefinedAccessTo(asList(admin, user)))
                .withAccesses(createRelationDefinedAccessTo(t_shirt, CREATE, UPDATE, DELETE))
                .build();

        final ActorType userActor = newActorTypeBuilder()
                .withName("UserActor")
                .withPrincipal(user)
                .withKind(ActorKind.HUMAN)
                .withAnonymous(false)
                .withManaged(true)
                .withClaims(newClaimBuilder().withAttribute(email1).withClaimType(ClaimType.EMAIL).build())
                .withIsActiveExpression("self.active")
                .withRealm("sandbox")
                .withAccesses(
                        createRelationDefinedAccessTo(user),
                        createRelationDefinedAccessTo(t_shirt, "CRUD_Special_FilterExpression::T-shirt!filter(s | s.t_shirtTitle == user)", CREATE, UPDATE, DELETE))
                .build();

        final List<NamespaceElement> namespaceElements = new ArrayList<>(asList(
                employee, userEmployee, adminEmployee, user, admin, t_shirt, userActor, adminActor, stringType, booleanType));

        build(MODEL_NAME, namespaceElements, log);
    }
}
