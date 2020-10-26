package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.Package;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.PackageBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.DataMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder.create;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder.create;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.util.Arrays.*;

/**
 * This itest is for testing java keywords as names of NamespaceElements.
 * In ideal cases these keywords should be valid.
 */
@Slf4j
public class CRUD_Object_JavaKeyWords implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_JavaKeyWords")
    public void testCRUDObjectJavaKeyWords() {
        final String MODEL_NAME = "CRUD_Object_JavaKeyWords";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(INTEGER));

        final Package aPackage = PackageBuilder.create().withName("package").withDemoAccessPoint(false).build();
        namespaceElements.add(aPackage);

        final EntityType aClass = createEntity("class")
                .withAttributes(DataMemberBuilder.create()
                                        .withName("int")
                                        .withDataType(INTEGER)
                                        .build())
                .withOperations(OperationBuilder.create()
                                        .withName("function")
                                        .withBinding("")
                                        .build())
                .build();
        namespaceElements.add(aClass);

        final EntityType anInterface = createEntity("interface").build();
        namespaceElements.add(anInterface);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAccesses(createRelationDefinedAccessTo(asList(aClass, anInterface)))
                .withKind(SYSTEM)
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType AccessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(AccessPoint);

        build(MODEL_NAME, namespaceElements, log, false);
    }

}
