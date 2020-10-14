package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.UPDATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_Inheritance_mixin_mapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Inheritance_mixin_mapped")
    public void testCRUDObjectInheritanceMixinMapped() {
        final String MODEL_NAME = "CRUD_Object_Inheritance_mixin_mapped";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(asList(STRING, INTEGER));

        /////////////////////////////////////////
        // ENTITY_D /////////////////////////////
        final EntityType entityC = createEntityWithIntegerAttribute("Entity_C").build();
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
                                       .withUpdateable(true)
                                       .withDeleteable(true)
                                       .withMemberType(DERIVED)
                                       .withRelationKind(ASSOCIATION)
                                       .withGetterExpression(
                                               MODEL_NAME + "::" + entityC.getName() + "!filter(e | e." + INTEGER_ATTRIBUTE_NAME + " > 5)")
                                       .build())
                .build();
        namespaceElements.add(transferObjectA);

        /////////////////////////////////////////
        // ENTITY_B /////////////////////////////
        final EntityType entityB = createEntity("Entity_B").build();
        namespaceElements.add(entityB);

        transferObjectA.setMapping(MappingBuilder.create().withTarget(entityB).build());

        /////////////////////////////////////////
        // TRANSFER_ENTITY_B ////////////////////
        final TransferObjectType transferEntityB = createMappedTransferObject(entityB, transferObjectA).build();
        namespaceElements.add(transferEntityB);

        /////////////////////////////////////////
        // ACCESS_POINT /////////////////////////
        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(transferEntityB, CREATE))
                .withAccesses(createRelationDefinedAccessTo(entityC, CREATE, UPDATE))
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withOperations(createDeleteAllOperation(MODEL_NAME, entityC, entityB))
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

}
