package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.OneWayRelationMember;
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
public class CRUD_Object_Inheritance_multiparent implements ITest {

    private static final String MUTUAL_OPERATION_NAME = "emptyAttr";

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_multiparent")
    public void testCRUDObjectInheritanceMultiparent() {
        // TODO test inherited relation operations when JNG-1573 is done
        final String MODEL_NAME = "CRUD_Object_Inheritance_multiparent";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        /////////////////////////////////////////
        // ENTITY_D /////////////////////////////
        final EntityType entityD = createEntity("Entity_D").build();
        namespaceElements.add(entityD);


        /////////////////////////////////////////
        // ENTITY_PARENT1 ///////////////////////
        final EntityType entityParent1 = EntityTypeBuilder.create()
                .withName("Entity_Parent1")
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("parent1Attr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedParent1Attr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.parent1Attr")
                                .build()))
                .withRelations(createStoredAssociationTo(entityD))
                .withOperations(asList(
                        createEmptyOperation("this.parent1Attr = \"empty\"", false),
                        createReturnInput(entityD)))
                .build();
        entityParent1.setMapping(MappingBuilder.create().withTarget(entityParent1).build());
        namespaceElements.add(entityParent1);

        /////////////////////////////////////////
        // ENTITY_E /////////////////////////////
        final EntityType entityE = createEntity("Entity_E").build();
        namespaceElements.add(entityE);

        /////////////////////////////////////////
        // ENTITY_PARENT2 ///////////////////////
        final EntityType entityParent2 = EntityTypeBuilder.create()
                .withName("Entity_Parent2")
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("parent2Attr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedParent2Attr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.parent2Attr")
                                .build()))
                .withRelations(createStoredAssociationTo(entityE))
                .withOperations(asList(
                        createEmptyOperation("this.parent2Attr = \"empty\"", false),
                        createReturnInput(entityE)))
                .build();
        entityParent2.setMapping(MappingBuilder.create().withTarget(entityParent2).build());
        namespaceElements.add(entityParent2);

        /////////////////////////////////////////
        // ENTITY_CHILD /////////////////////////
        final EntityType entityChild = createEntity("Entity_Child", entityParent1, entityParent2).build();
        entityChild.getOperations().add(createEmptyOperation("" +
                        "this.parent1Attr = \"ampey1\"\n" +
                        "this.parent2Attr = \"ampey2\"\n",
                true));
        namespaceElements.add(entityChild);

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(entityD, CREATE),
                        createRelationDefinedAccessTo(entityE, CREATE),
                        createRelationDefinedAccessTo(entityParent1, CREATE),
                        createRelationDefinedAccessTo(entityParent2, CREATE),
                        createRelationDefinedAccessTo(entityChild, CREATE, UPDATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME,
                        entityE, entityD, entityChild, entityParent1, entityParent2))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, entityD, CREATE),
                        createAccessTo(MODEL_NAME, entityE, CREATE),
                        createAccessTo(MODEL_NAME, entityParent1, CREATE),
                        createAccessTo(MODEL_NAME, entityParent2, CREATE),
                        createAccessTo(MODEL_NAME, entityChild, CREATE, UPDATE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

    private static OneWayRelationMember createStoredAssociationTo(final EntityType target) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withLower(0)
                .withUpper(-1)
                .withCreateable(true)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .build();
    }

    private static Operation createEmptyOperation(final String body, final boolean isInherited) {
        return OperationBuilder.create()
                .withName(MUTUAL_OPERATION_NAME)
                .withBinding(isInherited ? MUTUAL_OPERATION_NAME : "")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withBody(body)
                .build();
    }

    private static Operation createReturnInput(final EntityType target) {
        return OperationBuilder.create()
                .withName(toLowerFirst(target.getName()) + "_function")
                .withBinding("")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(target)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .withBody("return input")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(target)
                        .withLower(1)
                        .withUpper(1)
                        .build())
                .build();
    }

}
