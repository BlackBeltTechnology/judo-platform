package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccesspointBuilders;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.operation.OperationModifier;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.EsmValidationException;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.Class;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static java.util.Arrays.asList;

@Slf4j
public abstract class CRUD_Object {
    private static final String TARGET_TEST_CLASSES = "judo-platform-itest/target/test-classes";

    private static final String MODEL_NAME = "CRUD_Object";

    private static EntityType entityType;

    private static EntityType entityType1;
    private static TransferObjectType mappedTransferObjectType;

    private static TransferObjectType unmappedTransferObjectType;

    private static ActorType actorType;
    private static TransferObjectType accesspoint;

    private static EntityType initializer;

    private static EsmModel esmModel;
    private static Model model;

    private static final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>();

    public static void saveEsmModel() {
        createEsmModel();
        try {
            File modelFile = new File(TARGET_TEST_CLASSES, MODEL_NAME + "-esm.model");
            if (!modelFile.exists() && !modelFile.createNewFile())
                throw new IOException("Unable to create model file");

            esmModel.saveEsmModel(esmSaveArgumentsBuilder()
                    .file(modelFile)
                    .build());
        } catch (IOException e) {
            log.warn("Unable to save esm model", e);
        } catch (EsmValidationException e) {
            throw new RuntimeException("Esm model is not valid", e);
        }
    }

    private static void createEsmModel() {
        setupEsmModel();

        addEntity();
        addMappedTransferObjectType();
        addUnmappedTransferObjectType();

        addInitializer();

        addAccesspoint(); // FIXME error on deploying model (use call on undefined feature (accesspoint))
        accesspoint.getRelations().addAll(asList(
                connectToAccespoint(entityType),
                connectToAccespoint(mappedTransferObjectType),
                connectToAccespoint(unmappedTransferObjectType)
        ));

        addModel();

    }

    private static void setupEsmModel() {
        esmModel = EsmModel.buildEsmModel()
                .name(MODEL_NAME)
                .build();
    }

    private static void addEntity() {
        entityType = EntityTypeBuilder.create()
                .withName("Entity")
                .build();

        namespaceElements.add(entityType);
    }

    private static void addMappedTransferObjectType() {
        entityType1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .build();

        mappedTransferObjectType = TransferObjectTypeBuilder.create()
                .withName("MappedTransferObjectType")
                .withMapping(MappingBuilder.create().withTarget(entityType1).build())
                .build();

        namespaceElements.add((entityType1));
        namespaceElements.add((mappedTransferObjectType));
    }

    private static void addUnmappedTransferObjectType() {
        unmappedTransferObjectType = TransferObjectTypeBuilder.create()
                .withName("UnmappedTransferObjectType")
                .build();

        namespaceElements.add((unmappedTransferObjectType));
    }

    private static void addInitializer() {
        initializer = EntityTypeBuilder.create()
                .withName("Initializer")
                .withAbstract_(true)
                .withOperations(OperationBuilder.create()
                        .withName("init")
                        .withModifier(OperationModifier.STATIC)
                        .withBinding("Initializer")
                        .withBody("" +
                                "var CRUD_Object::Entity e = new CRUD_Object::Entity()\n" +
                                "var CRUD_Object::TransferEntity te = new CRUD_Object::TransferEntity()\n")
                        .build())
                .build();

        namespaceElements.add(initializer);
    }

    private static void addAccesspoint() {
        actorType = AccesspointBuilders.newActorTypeBuilder().build();
        accesspoint = TransferObjectTypeBuilder.create()
                .withName("Accesspoint")
                .withActorType(actorType)
                .build();

        esmModel.addContent(actorType);
        namespaceElements.add((accesspoint));
    }

    private static OneWayRelationMember connectToAccespoint(Class relationEnd) {
        return OneWayRelationMemberBuilder.create()
                .withName("Entity")
                .withCreateable(true)
                .withUpdateable(true)
                .withDeleteable(true)
                .withTarget(relationEnd)
                .withLower(0)
                .withUpper(1)
                .withRelationKind(RelationKind.AGGREGATION) // TODO check
                .withMemberType(MemberType.DERIVED) // TODO check
                .build();
    }

    private static void addModel() {
        model = ModelBuilder.create()
                .withName("M")
                .withElements(namespaceElements)
                .build();
        esmModel.addContent(model);
    }

    public static void main(String[] args) {
        saveEsmModel();
    }

}
