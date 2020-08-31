package hu.blackbelt.runtime.judo.platform.itest;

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
public class CRUD_Object_Inheritance_diamond implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_diamond")
    public void testCRUDObjectInheritanceDiamond() {
        // TODO test inherited relation operations when JNG-1573 is done
        final String MODEL_NAME = "CRUD_Object_Inheritance_diamond";
        final String MUTUAL_OPERATION_NAME = "emptyAttr";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        /////////////////////////////////////////
        // ENTITY_E /////////////////////////////
        final EntityType entityE = EntityTypeBuilder.create()
                .withName("Entity_E")
                .build();
        entityE.setMapping(MappingBuilder.create().withTarget(entityE).build());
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
                                .build()
                ))
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entityE.getName()))
                        .withTarget(entityE)
                        .withCreateable(true)
                        .withLower(0)
                        .withUpper(-1)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName(MUTUAL_OPERATION_NAME)
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("this.grandParentAttr = \"emptyGrandParent\"")
                                .build(),
                        OperationBuilder.create()
                                .withName(toLowerFirst(entityE.getName()) + "_function")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entityE)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entityE)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()))
                .build();
        entityGrandParent.setMapping(MappingBuilder.create().withTarget(entityGrandParent).build());
        namespaceElements.add(entityGrandParent);

        /////////////////////////////////////////
        // ENTITY_F /////////////////////////////
        final EntityType entityF = EntityTypeBuilder.create()
                .withName("Entity_F")
                .build();
        entityF.setMapping(MappingBuilder.create().withTarget(entityF).build());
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
                                .build()
                ))
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entityF.getName()))
                        .withTarget(entityF)
                        .withCreateable(true)
                        .withLower(0)
                        .withUpper(-1)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName(MUTUAL_OPERATION_NAME)
                                .withBinding(MUTUAL_OPERATION_NAME)
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("" +
                                        "this.grandParentAttr = \"emptyParentB\"\n" +
                                        "this.parentBAttr = \"emptyParentB\"")
                                .build(),
                        OperationBuilder.create()
                                .withName(toLowerFirst(entityF.getName()) + "_function")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entityF)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entityF)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()))
                .build();
        entityParentB.setMapping(MappingBuilder.create().withTarget(entityParentB).build());
        namespaceElements.add(entityParentB);

        /////////////////////////////////////////
        // ENTITY_G /////////////////////////////
        final EntityType entityG = EntityTypeBuilder.create()
                .withName("Entity_G")
                .build();
        entityG.setMapping(MappingBuilder.create().withTarget(entityG).build());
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
                                .build()
                ))
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entityG.getName()))
                        .withTarget(entityG)
                        .withCreateable(true)
                        .withLower(0)
                        .withUpper(-1)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName(MUTUAL_OPERATION_NAME)
                                .withBinding(MUTUAL_OPERATION_NAME)
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("" +
                                        "this.grandParentAttr = \"emptyParentC\"\n" +
                                        "this.parentCAttr = \"emptyParentC\"")
                                .build(),
                        OperationBuilder.create()
                                .withName(toLowerFirst(entityG.getName()) + "_function")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entityG)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entityG)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()))
                .build();
        entityParentC.setMapping(MappingBuilder.create().withTarget(entityParentC).build());
        namespaceElements.add(entityParentC);

        /////////////////////////////////////////
        // ENTITY_CHILD /////////////////////////
        final EntityType entityChild = EntityTypeBuilder.create()
                .withName("Entity_Child")
                .withGeneralizations(asList(
                        GeneralizationBuilder.create().withTarget(entityParentB).build(),
                        GeneralizationBuilder.create().withTarget(entityParentC).build()
                ))
                .withOperations(OperationBuilder.create()
                        .withName(MUTUAL_OPERATION_NAME)
                        .withBinding(MUTUAL_OPERATION_NAME)
                        .withStateful(true)
                        .withCustomImplementation(false)
                        .withOperationType(INSTANCE)
                        .withBody("" +
                                "this.grandParentAttr = \"ampey\"\n" +
                                "this.parentBAttr = \"ampey\"\n" +
                                "this.parentCAttr = \"ampey\"\n")
                        .build())
                .build();
        entityChild.setMapping(MappingBuilder.create().withTarget(entityChild).build());
        namespaceElements.add(entityChild);

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(createDeleteAllOperation(MODEL_NAME,
                        entityE, entityG, entityF, entityChild, entityParentB, entityParentC, entityGrandParent))
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, entityE, CREATE),
                        createAccessTo(MODEL_NAME, entityG, CREATE),
                        createAccessTo(MODEL_NAME, entityF, CREATE),
                        createAccessTo(MODEL_NAME, entityChild, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityParentB, CREATE),
                        createAccessTo(MODEL_NAME, entityParentC, CREATE),
                        createAccessTo(MODEL_NAME, entityGrandParent, CREATE)
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

}
