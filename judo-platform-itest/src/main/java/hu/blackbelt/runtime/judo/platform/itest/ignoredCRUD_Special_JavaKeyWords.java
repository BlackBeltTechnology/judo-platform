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

import java.util.ArrayList;
import java.util.Collections;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.runtime.judo.platform.itest.Generator.*;
import static java.util.Arrays.asList;

/**
 * This itest is for testing java keywords as names of NamespaceElements.
 * In ideal cases these keywords should be valid.
 */
@Slf4j
public class ignoredCRUD_Special_JavaKeyWords {

    public static void generateCRUDSpecialJavaKeyWords() {
        final String MODEL_NAME = "ignoredCRUD_Special_JavaKeyWords";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>(Collections.singletonList(INTEGER));

        final Package aPackage = PackageBuilder.create().withName("package").build();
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

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log, true); // TODO JNG-1737, JNG-1560
    }

}
