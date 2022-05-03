package hu.blackbelt.runtime.judo.platform.itest;

import com.fasterxml.jackson.core.json.UTF8DataInputJsonParser;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccesspointBuilders;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccesspointBuilders.newActorTypeBuilder;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newTransferObjectTypeBuilder;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.CREATE;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.build;

@Slf4j
public class CRUD_Special_Datatype {

    private static final String MODEL_NAME = "CRUD_Special_Datatype";

    @Test
    @DisplayName("Test CRUD_Special_Datatype")
    public void test() {
        final NumericType modeledDouble = NumericTypeBuilder.create().withName("Double").withPrecision(7).withScale(2).build();

        List<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(modeledDouble));

        EntityType tester = createEntity("Tester")
                .withAttributes(createMandatoryAttribute("attr", modeledDouble))
                .build();
        namespaceElements.add(tester);

        ActorType actorType = newActorTypeBuilder()
                .withName(ACTOR)
                .withKind(SYSTEM)
                .withAnonymous(true)
                .withAccesses(createRelationDefinedAccessTo(tester, CREATE))
                .build();
        namespaceElements.add(actorType);

        TransferObjectType accessPoint = newTransferObjectTypeBuilder()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);
    }

}
