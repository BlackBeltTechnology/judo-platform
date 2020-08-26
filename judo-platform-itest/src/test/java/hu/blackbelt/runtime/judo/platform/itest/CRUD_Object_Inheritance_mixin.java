package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.AGGREGATION;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.camelCase;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Inheritance_mixin implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_mixin")
    public void testCRUDObjectInheritanceMixin() {
        // TODO workaround unmapped to -> mapped to to be able to use derived attribute
        final String MODEL_NAME = "CRUD_Object_Inheritance_mixin";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(String, Integer));

        /////////////////////////////////////////
        // ENTITY_D /////////////////////////////
        final EntityType entityC = EntityTypeBuilder.create()
                .withName("Entity_C")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withMemberType(STORED)
                        .withDataType(Integer)
                        .withRequired(true)
                        .build())
                .build();
        entityC.setMapping(MappingBuilder.create().withTarget(entityC).build());
        namespaceElements.add(entityC);

        /////////////////////////////////////////
        // TRANSFER_OBJECT_A ////////////////////
        final TransferObjectType transferObjectA = TransferObjectTypeBuilder.create()
                .withName("TransferObject_A")
                .withAttributes(DataMemberBuilder.create()
                        .withName("derivedAttribute")
                        .withMemberType(DERIVED)
                        .withDataType(Integer)
                        .withGetterExpression("15")
                        .build())
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(camelCase(entityC.getName()))
                        .withTarget(entityC)
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withUpdateable(true)
                        .withDeleteable(true)
                        .withMemberType(DERIVED)
                        .withRelationKind(ASSOCIATION)
                        .withGetterExpression(
                                MODEL_NAME + "::" + entityC.getName() + "!filter(e | e.number > 5)")
                        .build())
                .build();
        namespaceElements.add(transferObjectA);

        /////////////////////////////////////////
        // ENTITY_B /////////////////////////////
        final EntityType entityB = EntityTypeBuilder.create()
                .withName("Entity_B")
                .build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());
        namespaceElements.add(entityB);

        //transferObjectA.setMapping(MappingBuilder.create().withTarget(entityB).build());

        /////////////////////////////////////////
        // TRANSFER_ENTITY_B ////////////////////
        final TransferObjectType transferEntityB = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityB.getName())
                .withMapping(MappingBuilder.create().withTarget(entityB).build())
                .withGeneralizations(GeneralizationBuilder.create().withTarget(transferObjectA).build())
                /* FIXME
                    a)
                        If this relation feature is included in model element, exception is caused because the name of
                        the relation is the same as the inherited relation. Which means inheriting the relation is
                        successful indeed, but operations to navigate through the relation is not generated in rest api.
                    b)
                        When creating an instance of TransferEntity_B, derivedAttribute is visible in the example model,
                        but when reading the instances it isn't listed in the attributes
                */
//                .withRelations(OneWayRelationMemberBuilder.create()
//                        .withName(camelCase(entityC.getName()))
//                        .withTarget(entityC)
//                        //.withInherited(InheritedRelationFeatureReferenceBuilder.create().build())
//                        .withLower(0)
//                        .withUpper(-1)
//                        .withCreateable(true)
//                        .withMemberType(DERIVED)
//                        .withRelationKind(ASSOCIATION)
//                        .withGetterExpression(MODEL_NAME + "::" + entityC.getName())
//                        .build())
                .build();
        namespaceElements.add(transferEntityB);

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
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
                                "delete " + MODEL_NAME + "::" + entityC.getName() + "\n" +
                                "delete " + MODEL_NAME + "::" + entityB.getName() + "\n")
                        .build())
                .withRelations(asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + transferEntityB.getName())
                                .withTarget(transferEntityB)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityB.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityC.getName())
                                .withTarget(entityC)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withUpdateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityC.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

}
