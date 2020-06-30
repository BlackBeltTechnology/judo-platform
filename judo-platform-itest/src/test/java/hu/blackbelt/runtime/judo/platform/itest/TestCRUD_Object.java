package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.EsmValidationException;
import hu.blackbelt.judo.meta.esm.structure.Class;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.junit.jupiter.api.Assertions.fail;

public class TestCRUD_Object {
    private static final String TARGET_TEST_CLASSES = "target/test-classes";
    private static final String MODEL_NAME = "TestCRUD_Object";

    private static void buildEsmModel() {
        final ArrayList<Class> classes = new ArrayList<>();

        final EsmModel esmModel = EsmModel.buildEsmModel()
                .name(MODEL_NAME)
                .build();

        final EntityType entity = EntityTypeBuilder.create()
                .withName("Entity")
                .build();
        classes.add(entity);

        final EntityType entity1 = EntityTypeBuilder.create()
                .withName("Entity1")
                .build();
        classes.add(entity1);

        final TransferObjectType transferEntity = TransferObjectTypeBuilder.create()
                .withName("TransferEntity")
                .withMapping(MappingBuilder.create().withTarget(entity1).build())
                .build();
        classes.add(transferEntity);

        final TransferObjectType transferObjectType = TransferObjectTypeBuilder.create()
                .withName("TransferObjectType")
                .build();
        classes.add(transferObjectType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(ActorTypeBuilder.create().build())
                .withRelations(Arrays.asList(
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToEntity")
                                .withTarget(entity)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entity.getName())
                                .build(),
                        OneWayRelationMemberBuilder.create()
                                .withName("accessToTransferEntity")
                                .withTarget(transferEntity)
                                .withMemberType(MemberType.DERIVED)
                                .withRelationKind(RelationKind.AGGREGATION)
                                .withGetterExpression(MODEL_NAME + "::" + entity1.getName())
                                .build()))
                .build();
        classes.add(accessPoint);

        final Model model = ModelBuilder.create()
                .withName(MODEL_NAME)
                .withElements(classes)
                .build();

        esmModel.addContent(model);

        saveModel(esmModel);

    }

    private static void saveModel(final EsmModel esmModel) {
        try {
            File modelFile = new File(TARGET_TEST_CLASSES, MODEL_NAME + "-esm.model");
            esmModel.saveEsmModel(esmSaveArgumentsBuilder()
                    .file(modelFile)
                    .build());
        } catch (IOException e) {
            fail("Unable to save model", e);
        } catch (EsmValidationException e) {
            fail("Esm model is not valid", e);
        }
    }

    @Test
    public void testMethod() {
        buildEsmModel();
    }

}
