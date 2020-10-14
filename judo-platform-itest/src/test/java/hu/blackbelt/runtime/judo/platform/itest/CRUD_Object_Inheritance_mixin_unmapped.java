package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.IOParameter.OUTPUT;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Inheritance_mixin_unmapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_mixin_unmapped")
    public void testCRUDObjectInheritanceMixinMapped() {
        final String MODEL_NAME = "CRUD_Object_Inheritance_mixin_unmapped";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(STRING, INTEGER));

        final EntityType entityC = createEntity("Entity_C").build();
        namespaceElements.add(entityC);

        final TransferObjectType transferObjectA = TransferObjectTypeBuilder.create()
                .withName("TransferObject_A")
                .withAttributes(DataMemberBuilder.create()
                                        .withName("derivedAttribute")
                                        .withMemberType(DERIVED)
                                        .withDataType(INTEGER)
                                        .withGetterExpression("15")
                                        .build())
                .withOperations(OperationBuilder.create()
                                        .withName("listAllEntityC")
                                        .withBinding("")
                                        .withStateful(false)
                                        .withCustomImplementation(false)
                                        .withOperationType(STATIC)
                                        .withBody("return " + MODEL_NAME + "::" + entityC.getName())
                                        .withOutput(ParameterBuilder.create()
                                                            .withLower(0)
                                                            .withUpper(-1)
                                                            .withTarget(entityC)
                                                            .withName(OUTPUT)
                                                            .build())
                                        .build())
                .build();
        namespaceElements.add(transferObjectA);

        final EntityType entityB = createEntity("Entity_B").build();
        namespaceElements.add(entityB);

        final TransferObjectType transferEntityB = createMappedTransferObject(entityB, transferObjectA).build();
        namespaceElements.add(transferEntityB);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(asList(transferEntityB, entityC), CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityB, entityC))
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

}
