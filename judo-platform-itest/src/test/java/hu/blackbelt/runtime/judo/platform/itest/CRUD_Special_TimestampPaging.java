package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.measure.DurationType;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.TimestampType;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newDataMemberBuilder;
import static hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders.newTimestampTypeBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;

@Slf4j
public class CRUD_Special_TimestampPaging {

    @Test
    @DisplayName("Test CRUD_Specials_TimestampPaging")
    public void testCRUDSpecialsTimestampPaging() {
        final String MODEL_NAME = "CRUD_Special_TimestampPaging";

        ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(STRING));

        TimestampType timestamp = newTimestampTypeBuilder()
                .withName("timestamp")
                .withBaseUnit(DurationType.MILLISECOND)
                .build();
        namespaceElements.add(timestamp);

        EntityType watch = createEntity("Watch")
                .withAttributes(
                        newDataMemberBuilder()
                                .withName("time")
                                .withRequired(true)
                                .withDataType(timestamp)
                                .withMemberType(STORED)
                                .build(),
                        newDataMemberBuilder()
                                .withName("autoTime")
                                .withDataType(timestamp)
                                .withMemberType(STORED)
                                .withDefaultExpression(MODEL_NAME + "::timestamp!now()")
                                .build(),
                        newDataMemberBuilder()
                                .withName("name")
                                .withRequired(true)
                                .withDataType(STRING)
                                .withMemberType(STORED)
                                .build())
                .build();
        namespaceElements.add(watch);

        ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAnonymous(true)
                .withKind(SYSTEM)
                .withAccesses(createRelationDefinedAccessTo(watch, CREATE))
                .build();
        namespaceElements.add(actorType);

        TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

}
