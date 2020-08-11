package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.operation.OperationType.STATIC;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.camelCase;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

public class CRUD_Object_Inheritance_mixin implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_mixin")
    public void testCRUDObjectInheritanceMixin() {
        final String MODEL_NAME = "CRUD_Object_Inheritance_mixin";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(String, Integer));

        /////////////////////////////////////////
        // ENTITY_D /////////////////////////////
        final EntityType entityD = EntityTypeBuilder.create()
                .withName("Entity_D")
                .build();
        entityD.setMapping(MappingBuilder.create().withTarget(entityD).build());
        namespaceElements.add(entityD);

        /////////////////////////////////////////
        // TRANSFER_OBJECT_A ////////////////////
        final TransferObjectType transferObjectA = TransferObjectTypeBuilder.create()
                .withName("TransferObject_A")
//                .withAttributes(DataMemberBuilder.create() // FIXME
//                        .withName("derivedAttribute")
//                        .withMemberType(DERIVED)
//                        .withDataType(Integer)
//                        .withGetterExpression("15")
//                        .build())
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(camelCase(entityD.getName()))
                        .withTarget(entityD)
                        .withLower(0)
                        .withUpper(-1)
                        .withCreateable(true)
                        .withMemberType(DERIVED)
                        .withRelationKind(ASSOCIATION)
                        .withGetterExpression(MODEL_NAME + "::" + entityD.getName())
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

        /////////////////////////////////////////
        // TRANSFER_ENTITY_B ////////////////////
        final TransferObjectType transferEntityB = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityB.getName())
                .withMapping(MappingBuilder.create().withTarget(entityB).build())
                .withGeneralizations(GeneralizationBuilder.create().withTarget(transferObjectA).build())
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
                                "delete " + MODEL_NAME + "::" + entityD.getName() + "\n" +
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
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(
                                        MODEL_NAME + "::" + transferEntityB.getMapping().getTarget().getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessTo" + entityD.getName())
                                .withTarget(entityD)
                                .withLower(0)
                                .withUpper(-1)
                                .withCreateable(true)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withGetterExpression(MODEL_NAME + "::" + entityD.getName())
                                .build()
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements);

    }

}
