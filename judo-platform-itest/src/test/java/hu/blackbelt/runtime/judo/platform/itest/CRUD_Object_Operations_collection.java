package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.MemberType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.MAPPED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

@Slf4j
public class CRUD_Object_Operations_collection implements ITest {

    @Test
    @Disabled // TODO JNG-1607
    @DisplayName("Test CRUD_Object_Operations_collection")
    public void testCRUDObjectOperations() {
        // TODO full refactor
        final String MODEL_NAME = "CRUD_Object_Operations_collection";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(singletonList(INTEGER));

        ///////////////////////////////////////////
        // ENTITY_B ///////////////////////////////
        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(STORED)
                        .withDataType(INTEGER)
                        .build())
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        ///////////////////////////////////////////
        // ENTITY_A ///////////////////////////////
        final EntityType entityA = EntityTypeBuilder.create()
                .withName("Entity_A")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(STORED)
                        .withDataType(INTEGER)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("increaseParamNumber")
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entityB)
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                // TODO JNG-1607
                                .withBody("" +
                                        "if(input!any()!isDefined()) {\n" +
                                        "    input!any().number = input!any().number + 1\n" +
                                        "    return input\n" +
                                        "}\n")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entityB)
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .build(),
                        OperationBuilder.create()
                                .withName("returnInput")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(entityB)
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(entityB)
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .build()))
                .build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());
        namespaceElements.add(entityA);

        ///////////////////////////////////////////
        // ENTITY_D ///////////////////////////////
        final DataMember entityDNumber = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(INTEGER)
                .build();

        final EntityType entityD = EntityTypeBuilder.create()
                .withName("Entity_D")
                .withAttributes(entityDNumber)
                .build();
        entityD.setMapping(MappingBuilder.create().withTarget(entityD).build());
        namespaceElements.add(entityD);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_D //////////////////////
        final TransferObjectType transferEntityD = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityD.getName())
                .withMapping(MappingBuilder.create().withTarget(entityD).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withMemberType(MemberType.MAPPED)
                        .withBinding(entityDNumber)
                        .withDataType(INTEGER)
                        .withRequired(true)
                        .build())
                .build();
        namespaceElements.add(transferEntityD);

        ///////////////////////////////////////////
        // ENTITY_C ///////////////////////////////
        final DataMember entityCNumber = DataMemberBuilder.create()
                .withName("number")
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(INTEGER)
                .build();

        final Operation entityCIncreaseParamNumber = OperationBuilder.create()
                .withName("increaseParamNumber")
                .withBinding("")
                .withStateful(true)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(entityD)
                        .withLower(0)
                        .withUpper(-1)
                        .build())
                // TODO JNG-1607
                .withBody("" +
                        "if(input!any()!isDefined()) {\n" +
                        "    input!any().number = input!any().number + 1\n" +
                        "    return input\n" +
                        "}\n")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(entityD)
                        .withLower(0)
                        .withUpper(-1)
                        .build())
                .build();

        final Operation entityCReturnInput = OperationBuilder.create()
                .withName("returnInput")
                .withBinding("")
                .withStateful(false)
                .withCustomImplementation(false)
                .withOperationType(INSTANCE)
                .withInput(ParameterBuilder.create()
                        .withName("input")
                        .withTarget(entityD)
                        .withLower(0)
                        .withUpper(-1)
                        .build())
                .withBody("return input")
                .withOutput(ParameterBuilder.create()
                        .withName("output")
                        .withTarget(entityD)
                        .withLower(0)
                        .withUpper(-1)
                        .build())
                .build();

        final EntityType entityC = EntityTypeBuilder.create()
                .withName("Entity_C")
                .withAttributes(entityCNumber)
                .withOperations(asList(
                        entityCIncreaseParamNumber,
                        entityCReturnInput))
                .build();
        entityC.setMapping(MappingBuilder.create().withTarget(entityC).build());
        namespaceElements.add(entityC);

        ///////////////////////////////////////////
        // TRANSFER_ENTITY_C //////////////////////
        final TransferObjectType transferEntityC = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityC.getName())
                .withMapping(MappingBuilder.create().withTarget(entityC).build())
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withRequired(true)
                        .withMemberType(MAPPED)
                        .withBinding(entityCNumber)
                        .withDataType(INTEGER)
                        .build())
                .withOperations(asList(
                        OperationBuilder.create()
                                .withName("increaseParamNumber")
                                .withBinding("increaseParamNumber")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(OperationType.MAPPED)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(transferEntityD.getMapping().getTarget())
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                // TODO JNG-1607
                                .withBody("" +
                                        "if(input!any()!isDefined()) {\n" +
                                        "    input!any().number = input!any().number + 1\n" +
                                        "    return input\n" +
                                        "}\n")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(transferEntityD.getMapping().getTarget())
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .build(),
                        OperationBuilder.create()
                                .withName("returnInput")
                                .withBinding("returnInput")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(OperationType.MAPPED)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(transferEntityD.getMapping().getTarget())
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(transferEntityD.getMapping().getTarget())
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .build()))
                .build();
        namespaceElements.add(transferEntityC);

        ///////////////////////////////////////////
        // ACCESS_POINT ///////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withAccesses(
                        createRelationDefinedAccessTo(entityA, CREATE),
                        createRelationDefinedAccessTo(entityB, CREATE),
                        createRelationDefinedAccessTo(transferEntityC, CREATE),
                        createRelationDefinedAccessTo(transferEntityD, CREATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(asList(
                        createDeleteAllOperation(MODEL_NAME, entityA, entityB, entityC, entityD),
                        OperationBuilder.create()
                                .withName("increaseParamNumber")
                                .withBinding("")
                                .withStateful(true)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(transferEntityD)
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                // TODO JNG-1607
                                .withBody("" +
                                        "if(input!any()!isDefined()) {\n" +
                                        "    input!any().number = input!any().number + 1\n" +
                                        "    return input\n" +
                                        "}\n")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(transferEntityD)
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .build(),
                        OperationBuilder.create()
                                .withName("returnInput")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(STATIC)
                                .withInput(ParameterBuilder.create()
                                        .withName("input")
                                        .withTarget(transferEntityD)
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .withBody("return input")
                                .withOutput(ParameterBuilder.create()
                                        .withName("output")
                                        .withTarget(transferEntityD)
                                        .withLower(0)
                                        .withUpper(-1)
                                        .build())
                                .build()))
                .withActorType(actorType)
                .withRelations(
                        createAccessTo(MODEL_NAME, entityA, CREATE),
                        createAccessTo(MODEL_NAME, entityB, CREATE),
                        createAccessTo(MODEL_NAME, transferEntityC, CREATE),
                        createAccessTo(MODEL_NAME, transferEntityD, CREATE))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

}
