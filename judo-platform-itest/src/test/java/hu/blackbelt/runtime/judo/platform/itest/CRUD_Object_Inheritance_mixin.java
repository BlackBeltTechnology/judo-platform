package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Inheritance_mixin implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_mixin")
    public void testCRUDObjectInheritanceMixin() {
        final String MODEL_NAME = "CRUD_Object_Inheritance_mixin";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(STRING, INTEGER));

        /////////////////////////////////////////
        // ENTITY_D /////////////////////////////
        final EntityType entityC = EntityTypeBuilder.create()
                .withName("Entity_C")
                .withAttributes(DataMemberBuilder.create()
                        .withName("number")
                        .withMemberType(STORED)
                        .withDataType(INTEGER)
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
                        .withDataType(INTEGER)
                        .withGetterExpression("15")
                        .build())
                .withRelations(OneWayRelationMemberBuilder.create()
                        .withName(toLowerFirst(entityC.getName()))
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

        // FIXME This is a workaround -> basically transferObjectA should be unmapped to
        transferObjectA.setMapping(MappingBuilder.create().withTarget(entityB).build());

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
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityC, entityB))
                .withRelations(asList(
                        createAccessTo(MODEL_NAME, transferEntityB, CREATE),
                        createAccessTo(MODEL_NAME, entityC, CREATE, UPDATE)
                ))
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

}
