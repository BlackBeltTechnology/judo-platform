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
public class CRUD_Object_Inheritance_multiparent implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_multiparent")
    public void testCRUDObjectInheritanceMultiparent() {
        // TODO test inherited relation operations when JNG-1573 is done
        final String MODEL_NAME = "CRUD_Object_Inheritance_multiparent";
        final String MUTUAL_OPERATION_NAME = "emptyAttr";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        /////////////////////////////////////////
        // ENTITY_D /////////////////////////////
        final EntityType entityD = EntityTypeBuilder.create()
                .withName("Entity_D")
                .build();
        entityD.setMapping(MappingBuilder.create().withTarget(entityD).build());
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
                                .withName(MUTUAL_OPERATION_NAME)
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("this.parent1Attr = \"empty\"")
                                .build(),
                        OperationBuilder.create()
                                .withName(toLowerFirst(entityD.getName()) + "_function")
                                .withBinding("")
                                .withStateful(true)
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
                                .build()
                ))
                .build();
        entityParent1.setMapping(MappingBuilder.create().withTarget(entityParent1).build());
        namespaceElements.add(entityParent1);

        /////////////////////////////////////////
        // ENTITY_E /////////////////////////////
        final EntityType entityE = EntityTypeBuilder.create()
                .withName("Entity_E")
                .build();
        entityE.setMapping(MappingBuilder.create().withTarget(entityE).build());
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
                                .withName(MUTUAL_OPERATION_NAME)
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("this.parent2Attr = \"empty\"")
                                .build(),
                        OperationBuilder.create()
                                .withName(toLowerFirst(entityE.getName()) + "_function")
                                .withBinding("")
                                .withStateful(true)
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
                                .build()
                ))
                .build();
        entityParent2.setMapping(MappingBuilder.create().withTarget(entityParent2).build());
        namespaceElements.add(entityParent2);

        /////////////////////////////////////////
        // ENTITY_CHILD /////////////////////////
        final EntityType entityChild = EntityTypeBuilder.create()
                .withName("Entity_Child")
                .withGeneralizations(asList(
                        GeneralizationBuilder.create().withTarget(entityParent1).build(),
                        GeneralizationBuilder.create().withTarget(entityParent2).build()
                ))
                .withOperations(OperationBuilder.create()
                        .withName(MUTUAL_OPERATION_NAME)
                        .withBinding(MUTUAL_OPERATION_NAME)
                        .withStateful(true)
                        .withCustomImplementation(false)
                        .withOperationType(INSTANCE)
                        .withBody("" +
                                "this.parent1Attr = \"ampey1\"\n" +
                                "this.parent2Attr = \"ampey2\"\n")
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
                        entityE, entityD, entityChild, entityParent1, entityParent2))
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, entityD, CREATE),
                        createAccessTo(MODEL_NAME, entityE, CREATE),
                        createAccessTo(MODEL_NAME, entityParent1, CREATE),
                        createAccessTo(MODEL_NAME, entityParent2, CREATE),
                        createAccessTo(MODEL_NAME, entityChild, CREATE, UPDATE)
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

}
