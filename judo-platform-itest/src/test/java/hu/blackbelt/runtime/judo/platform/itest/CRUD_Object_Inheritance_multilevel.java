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
import java.util.Collections;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.toLowerFirst;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Inheritance_multilevel implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_multilevel")
    public void testCRUDObjectInheritanceMultilevel() {
        // TODO test inherited relation operations when JNG-1573 is done
        final String MODEL_NAME = "CRUD_Object_Inheritance_multilevel";
        final String MUTUAL_OPERATION_NAME = "emptyAttr";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(String));

        /////////////////////////////////////////
        // ENTITY_D /////////////////////////////
        final EntityType entityD = EntityTypeBuilder.create()
                .withName("Entity_D")
                .build();
        entityD.setMapping(MappingBuilder.create().withTarget(entityD).build());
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
                                .withDataType(String)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedGrandParentAttr")
                                .withMemberType(DERIVED)
                                .withDataType(String)
                                .withGetterExpression("self.grandParentAttr")
                                .build()
                ))
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entityD.getName()))
                        .withTarget(entityD)
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName(toLowerFirst(entityD.getName()) + "_function")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entityD)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entityD)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build(),
                        OperationBuilder.create()
                                .withName(MUTUAL_OPERATION_NAME)
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("this.grandParentAttr = \"emptyGrandParent\"")
                                .build()
                ))
                .build();
        entityGrandParent.setMapping(MappingBuilder.create().withTarget(entityGrandParent).build());
        namespaceElements.add(entityGrandParent);

        /////////////////////////////////////////
        // ENTITY_E /////////////////////////////
        final EntityType entityE = EntityTypeBuilder.create()
                .withName("Entity_E")
                .build();
        entityE.setMapping(MappingBuilder.create().withTarget(entityE).build());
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
                                .withDataType(String)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("derivedParentAttr")
                                .withMemberType(DERIVED)
                                .withDataType(String)
                                .withGetterExpression("self.parentAttr")
                                .build()
                ))
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entityE.getName()))
                        .withTarget(entityE)
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName(toLowerFirst(entityE.getName()) + "_function")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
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
                                .build(),
                        OperationBuilder.create()
                                .withName(MUTUAL_OPERATION_NAME)
                                .withBinding(MUTUAL_OPERATION_NAME)
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("" +
                                        "this.grandParentAttr = \"emptyParent\"\n" +
                                        "this.parentAttr = \"emptyParent\"\n")
                                .build()
                ))
                .build();
        entityParent.setMapping(MappingBuilder.create().withTarget(entityParent).build());
        namespaceElements.add(entityParent);

        /////////////////////////////////////////
        // ENTITY_CHILD /////////////////////////
        final EntityType entityChild = EntityTypeBuilder.create()
                .withName("Entity_Child")
                .withGeneralizations(GeneralizationBuilder.create().withTarget(entityParent).build())
                .withOperations(OperationBuilder.create()
                        .withName(MUTUAL_OPERATION_NAME)
                        .withBinding(MUTUAL_OPERATION_NAME)
                        .withStateful(true)
                        .withCustomImplementation(false)
                        .withOperationType(INSTANCE)
                        .withBody("" +
                                "this.grandParentAttr = \"ampey\"\n" +
                                "this.parentAttr = \"ampey\"\n")
                        .build())
                .build();
        entityChild.setMapping(MappingBuilder.create().withTarget(entityChild).build());
        namespaceElements.add(entityChild);

        /////////////////////////////////////////
        // ACCESSPOINT //////////////////////////
        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(OperationBuilder.create()
                        .withName("deleteAll")
                        .withBinding("")
                        .withStateful(true)
                        .withCustomImplementation(false)
                        .withOperationType(STATIC)
                        .withBody("" +
                                "delete " + MODEL_NAME + "::" + entityChild.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityE.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityParent.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityD.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityGrandParent.getName() + "\n")
                        .build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityGrandParent.getName())
                                .withTarget(entityGrandParent)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityGrandParent.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityD.getName())
                                .withTarget(entityD)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityD.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityParent.getName())
                                .withTarget(entityParent)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityParent.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityE.getName())
                                .withTarget(entityE)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityE.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityChild.getName())
                                .withTarget(entityChild)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityChild.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

}
