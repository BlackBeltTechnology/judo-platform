package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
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
import java.util.Collections;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Inheritance_multilevel implements ITest {

    private static final String MUTUAL_OPERATION_NAME = "emptyAttr";

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_multilevel")
    public void testCRUDObjectInheritanceMultilevel() {
        // TODO test inherited relation operations when JNG-1573 is done
        final String MODEL_NAME = "CRUD_Object_Inheritance_multilevel";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(STRING));

        /////////////////////////////////////////
        // ENTITY_D /////////////////////////////
        final EntityType entityD = createEntity("Entity_D").build();
        namespaceElements.add(entityD);

        /////////////////////////////////////////
        // ENTITY_GRANDPARENT ///////////////////
        final EntityType entityGrandParent = EntityTypeBuilder.create()
                .withName("Entity_GrandParent")
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("grandParentAttr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedGrandParentAttr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.grandParentAttr")
                                .build()))
                .withRelations(createStoredAssociationTo(entityD))
                .withOperations(asList(
                        createReturnInput(entityD),
                        createEmptyOperation("this.grandParentAttr = \"emptyGrandParent\"", false)))
                .build();
        entityGrandParent.setMapping(MappingBuilder.create().withTarget(entityGrandParent).build());
        namespaceElements.add(entityGrandParent);

        /////////////////////////////////////////
        // ENTITY_E /////////////////////////////
        final EntityType entityE = createEntity("Entity_E").build();
        namespaceElements.add(entityE);

        /////////////////////////////////////////
        // ENTITY_PARENT ////////////////////////
        final EntityType entityParent = EntityTypeBuilder.create()
                .withName("Entity_Parent")
                .withGeneralizations(GeneralizationBuilder.create().withTarget(entityGrandParent).build())
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("parentAttr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedParentAttr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.parentAttr")
                                .build()))
                .withRelations(createStoredAssociationTo(entityE))
                .withOperations(asList(
                        createReturnInput(entityE),
                        createEmptyOperation("" +
                                "this.grandParentAttr = \"emptyParent\"\n" +
                                "this.parentAttr = \"emptyParent\"\n", true)))
                .build();
        entityParent.setMapping(MappingBuilder.create().withTarget(entityParent).build());
        namespaceElements.add(entityParent);

        /////////////////////////////////////////
        // ENTITY_CHILD /////////////////////////
        final EntityType entityChild = EntityTypeBuilder.create()
                .withName("Entity_Child")
                .withGeneralizations(GeneralizationBuilder.create().withTarget(entityParent).build())
                .withOperations(createEmptyOperation("" +
                        "this.grandParentAttr = \"ampey\"\n" +
                        "this.parentAttr = \"ampey\"\n", true))
                .build();
        entityChild.setMapping(MappingBuilder.create().withTarget(entityChild).build());
        namespaceElements.add(entityChild);

        /////////////////////////////////////////
        // ACCESSPOINT //////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(entityGrandParent, CREATE),
                        createRelationDefinedAccessTo(entityD, CREATE),
                        createRelationDefinedAccessTo(entityParent, CREATE),
                        createRelationDefinedAccessTo(entityE, CREATE),
                        createRelationDefinedAccessTo(entityChild, CREATE, UPDATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME,
                        entityChild, entityE, entityParent, entityD, entityGrandParent))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, entityGrandParent, CREATE),
                        createAccessTo(MODEL_NAME, entityD, CREATE),
                        createAccessTo(MODEL_NAME, entityParent, CREATE),
                        createAccessTo(MODEL_NAME, entityE, CREATE),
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

    private static Operation createReturnInput(final EntityType target) {
        return OperationBuilder.create()
                .withName(toLowerFirst(target.getName()) + "_function")
                .withBinding("")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(OperationType.INSTANCE)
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

}
