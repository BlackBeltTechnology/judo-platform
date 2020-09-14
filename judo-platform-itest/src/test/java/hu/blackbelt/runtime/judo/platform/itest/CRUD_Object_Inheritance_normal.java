package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Inheritance_normal implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_normal")
    public void testCRUDObjectInheritanceNormal() {
        final String MODEL_NAME = "CRUD_Object_Inheritance_normal";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        final EntityType entityB = createEntity("Entity_B").build();
        namespaceElements.add(entityB);

        final EntityType entityParent = EntityTypeBuilder.create()
                .withName("Entity_Parent")
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("stringAttr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedAttr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.stringAttr")
                                .build()))
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entityB.getName()))
                        .withTarget(entityB)
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build())
                .withOperations(OperationBuilder.create()
                        .withName("returnInput")
                        .withBinding("")
                        .withStateful(false)
                        .withCustomImplementation(false)
                        .withOperationType(INSTANCE)
                        .withInput(ParameterBuilder.create()
                                .withTarget(entityB)
                                .withLower(1)
                                .withUpper(1)
                                .withName("input")
                                .build())
                        .withBody("return input")
                        .withOutput(ParameterBuilder.create()
                                .withTarget(entityB)
                                .withLower(1)
                                .withUpper(1)
                                .withName("output")
                                .build())
                        .build())
                .build();
        entityParent.setMapping(MappingBuilder.create().withTarget(entityParent).build());
        namespaceElements.add(entityParent);

        final EntityType entityDerived = createEntity("Entity_Derived", entityParent).build();
        namespaceElements.add(entityDerived);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(entityB, CREATE),
                        createRelationDefinedAccessTo(entityParent, CREATE),
                        createRelationDefinedAccessTo(entityDerived, CREATE, UPDATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityB, entityDerived, entityParent))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, entityB, CREATE),
                        createAccessTo(MODEL_NAME, entityParent, CREATE),
                        createAccessTo(MODEL_NAME, entityDerived, CREATE, UPDATE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

}
