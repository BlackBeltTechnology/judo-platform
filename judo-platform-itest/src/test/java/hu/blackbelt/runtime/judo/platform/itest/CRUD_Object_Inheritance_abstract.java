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

import static hu.blackbelt.judo.meta.esm.operation.OperationType.ABSTRACT;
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
public class CRUD_Object_Inheritance_abstract implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_abstract")
    public void testCRUDObjectInheritanceAbstract() {
        final String MODEL_NAME = "CRUD_Object_Inheritance_abstract";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(STRING));

        /////////////////////////////////////////
        // ENTITY_C /////////////////////////////
        final EntityType entityC = EntityTypeBuilder.create()
                .withName("Entity_C")
                .build();
        entityC.setMapping(MappingBuilder.create().withTarget(entityC).build());
        namespaceElements.add(entityC);

        /////////////////////////////////////////
        // ENTITY_A /////////////////////////////
        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .withAbstract_(true)
                .withAttributes(asList(
                        DataMemberBuilder.create()
                                .withName("absStoredAttr")
                                .withRequired(true)
                                .withMemberType(STORED)
                                .withDataType(STRING)
                                .build(),
                        DataMemberBuilder.create()
                                .withName("absDerivedAttr")
                                .withMemberType(DERIVED)
                                .withDataType(STRING)
                                .withGetterExpression("self.absStoredAttr")
                                .build()
                ))
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entityC.getName()))
                        .withTarget(entityC)
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withMemberType(STORED)
                        .withRelationKind(ASSOCIATION)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("absOperation")
                                .withBinding("")
                                .withOperationType(ABSTRACT)
                                .build(),
                        OperationBuilder.create()
                                .withName("absReturnInput")
                                .withBinding("")
                                .withOperationType(ABSTRACT)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entityC)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entityC)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()
                ))
                .build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        /////////////////////////////////////////
        // ENTITY_B /////////////////////////////
        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withGeneralizations(GeneralizationBuilder.create().withTarget(entityA).build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("absOperation")
                                .withBinding("absOperation")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody("" +
                                        "var " + MODEL_NAME + "::" + entityC.getName() + "[] c = " +
                                        "" + MODEL_NAME + "::" + entityC.getName())
                                .build(),
                        OperationBuilder.create()
                                .withName("absReturnInput")
                                .withBinding("absReturnInput")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entityC)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entityC)
                                        .withLower(1)
                                        .withUpper(1)
                                        .build())
                                .build()
                ))
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(ActorTypeBuilder.create().build())
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityC, entityB, entityA))
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, entityA),
                        createAccessTo(MODEL_NAME, entityB, CREATE, UPDATE),
                        createAccessTo(MODEL_NAME, entityC, CREATE)
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

}
