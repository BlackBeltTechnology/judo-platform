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
public class CRUD_Object_Inheritance_diamond implements ITest {

    private static final String MUTUAL_OPERATION_NAME = "emptyAttr";

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_diamond")
    public void testCRUDObjectInheritanceDiamond() {
        // TODO test inherited relation operations when JNG-1573 is done
        final String MODEL_NAME = "CRUD_Object_Inheritance_diamond";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        /////////////////////////////////////////
        // ENTITY_E /////////////////////////////
        final EntityType entityE = createEntity("Entity_E").build();
        namespaceElements.add(entityE);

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
                .withRelations(createStoredAssociationTo(entityE))
                .withOperations(asList(
                        createEmptyOperation("this.grandParentAttr = \"emptyGrandParent\"", false),
                        createReturnInput(entityE)))
                .build();
        entityGrandParent.setMapping(MappingBuilder.create().withTarget(entityGrandParent).build());
        namespaceElements.add(entityGrandParent);

        /////////////////////////////////////////
        // ENTITY_F /////////////////////////////
        final EntityType entityF = createEntity("Entity_F").build();
        namespaceElements.add(entityF);

        /////////////////////////////////////////
        // ENTITY_PARENT_B //////////////////////
        final EntityType entityParentB = EntityTypeBuilder.create()
                .withName("Entity_Parent_B")
                .withGeneralizations(GeneralizationBuilder.create().withTarget(entityGrandParent).build())
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("parentBAttr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedParentBAttr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.parentBAttr")
                                .build()))
                .withRelations(createStoredAssociationTo(entityF))
                .withOperations(asList(
                        createEmptyOperation("" +
                                "this.grandParentAttr = \"emptyParentB\"\n" +
                                "this.parentBAttr = \"emptyParentB\"", true),
                        createReturnInput(entityF)))
                .build();
        entityParentB.setMapping(MappingBuilder.create().withTarget(entityParentB).build());
        namespaceElements.add(entityParentB);

        /////////////////////////////////////////
        // ENTITY_G /////////////////////////////
        final EntityType entityG = createEntity("Entity_G").build();
        namespaceElements.add(entityG);

        /////////////////////////////////////////
        // ENTITY_PARENT_C //////////////////////
        final EntityType entityParentC = EntityTypeBuilder.create()
                .withName("Entity_Parent_C")
                .withGeneralizations(GeneralizationBuilder.create().withTarget(entityGrandParent).build())
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("parentCAttr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedParentCAttr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.parentCAttr")
                                .build()))
                .withRelations(createStoredAssociationTo(entityG))
                .withOperations(asList(
                        createEmptyOperation("" +
                                "this.grandParentAttr = \"emptyParentC\"\n" +
                                "this.parentCAttr = \"emptyParentC\"", true),
                        createReturnInput(entityG)))
                .build();
        entityParentC.setMapping(MappingBuilder.create().withTarget(entityParentC).build());
        namespaceElements.add(entityParentC);

        /////////////////////////////////////////
        // ENTITY_CHILD /////////////////////////
        final EntityType entityChild = createEntity("Entity_Child", entityParentB, entityParentC).build();
        entityChild.getOperations().add(createEmptyOperation("" +
                "this.grandParentAttr = \"ampey\"\n" +
                "this.parentBAttr = \"ampey\"\n" +
                "this.parentCAttr = \"ampey\"\n", true));
        namespaceElements.add(entityChild);

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(entityE, CREATE),
                        createRelationDefinedAccessTo(entityG, CREATE),
                        createRelationDefinedAccessTo(entityF, CREATE),
                        createRelationDefinedAccessTo(entityChild, CREATE, UPDATE),
                        createRelationDefinedAccessTo(entityParentB, CREATE),
                        createRelationDefinedAccessTo(entityParentC, CREATE),
                        createRelationDefinedAccessTo(entityGrandParent, CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME,
                        entityE, entityG, entityF, entityChild, entityParentB, entityParentC, entityGrandParent))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, entityE, CREATE),
                        createAccessTo(MODEL_NAME, entityG, CREATE),
                        createAccessTo(MODEL_NAME, entityF, CREATE),
                        createAccessTo(MODEL_NAME, entityChild, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityParentB, CREATE),
                        createAccessTo(MODEL_NAME, entityParentC, CREATE),
                        createAccessTo(MODEL_NAME, entityGrandParent, CREATE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

    private static OneWayRelationMember createStoredAssociationTo(EntityType target) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withCreateable(true)
                .withLower(0)
                .withUpper(-1)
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
                .withStateful(false)
                .withCustomImplementation(false)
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
