package hu.blackbelt.runtime.judo.platform.itest;

import com.google.common.collect.ImmutableSet;
import hu.blackbelt.epsilon.runtime.execution.exceptions.ScriptExecutionException;
import hu.blackbelt.epsilon.runtime.execution.impl.Slf4jLog;
import hu.blackbelt.judo.meta.esm.accesspoint.Access;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccessBuilder;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.operation.Parameter;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.EsmValidationException;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.FlatPrimitiveType;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel.PsmValidationException;
import hu.blackbelt.judo.tatami.core.workflow.engine.WorkFlowEngine;
import hu.blackbelt.judo.tatami.core.workflow.flow.WorkFlow;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.esm2psm.Esm2PsmWork;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSetupParameters;
import hu.blackbelt.judo.tatami.workflow.PsmDefaultWorkflow;
import lombok.AllArgsConstructor;
import lombok.NonNull;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.*;

import static hu.blackbelt.judo.meta.esm.runtime.EsmEpsilonValidator.calculateEsmValidationScriptURI;
import static hu.blackbelt.judo.meta.esm.runtime.EsmEpsilonValidator.validateEsm;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.*;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.SaveArguments.psmSaveArgumentsBuilder;
import static hu.blackbelt.judo.tatami.core.workflow.engine.WorkFlowEngineBuilder.aNewWorkFlowEngine;
import static hu.blackbelt.judo.tatami.core.workflow.flow.SequentialFlow.Builder.aNewSequentialFlow;
import static hu.blackbelt.judo.tatami.esm2psm.Esm2Psm.calculateEsm2PsmTransformationScriptURI;
import static hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave.saveModels;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.IOParameter.INPUT;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.IOParameter.OUTPUT;
import static java.lang.String.format;
import static java.util.Arrays.stream;
import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class ITest {
    static final String ACCESS_POINT = "AccessPoint";
    static final String ACTOR = "Actor";
    static final String STRING_TYPE_NAME = "String";
    static final String INTEGER_TYPE_NAME = "Integer";
    static final String DOUBLE_TYPE_NAME = "Double";
    static final String STRING_ATTRIBUTE_NAME = "stringAttr";
    static final String INTEGER_ATTRIBUTE_NAME = "integerAttr";
    static final String ACCESS_PREFIX = "accessTo";

    static final StringType STRING = StringTypeBuilder.create().withName(STRING_TYPE_NAME).withMaxLength(255).build();
    static final NumericType INTEGER = NumericTypeBuilder.create().withName(INTEGER_TYPE_NAME).withPrecision(10).withScale(0).build();
    static final NumericType DOUBLE = NumericTypeBuilder.create().withName(DOUBLE_TYPE_NAME).withPrecision(12).withScale(2).build();

    private static final boolean GENERATE_SWAGGER = Boolean.parseBoolean(System.getenv("JUDO_PLATFORM_ITEST_GENERATE_SWAGGER"));

    private ITest() {
    }

    /**
     * Create EsmModel from namespaceElements, run syntactic and semantic tests then save it to a file (optional)
     *
     * @param modelName         EsmModel's name
     * @param namespaceElements EsmModel's model elements
     * @param log               logger for syntactic and semantic tests
     * @param saveModel         if true save to a file, do nothing otherwise
     */
    @NonNull
    static void build(final String modelName, final List<NamespaceElement> namespaceElements, final Logger log, boolean saveModel) {
        final Model model = ModelBuilder.create()
                .withName(modelName)
                .withElements(namespaceElements)
                .build();

        final EsmModel esmModel = EsmModel.buildEsmModel()
                .name(modelName)
                .build();
        esmModel.addContent(model);

        try {
            assertTrue(esmModel.isValid(), esmModel.getDiagnosticsAsString());
            validateEsm(new Slf4jLog(log), esmModel, calculateEsmValidationScriptURI());

            if (saveModel) {
                final String MODEL_DESTINATION = "target/classes/model";
                final String ESM_MODEL_NAME = modelName + "-esm.model";
                final String PSM_MODEL_NAME = ESM_MODEL_NAME.replace("esm", "psm");
                final String PSM_MODEL_FILE = MODEL_DESTINATION + "/" + PSM_MODEL_NAME;

                final File MODEL_DESTINATION_DIR = new File(MODEL_DESTINATION);

                if (!MODEL_DESTINATION_DIR.exists()) {
                    assertTrue(MODEL_DESTINATION_DIR.mkdirs(), MODEL_DESTINATION_DIR.getAbsolutePath() + " cannot be created for models");
                }

                final List<String> DIALECT_LIST = new ArrayList<>(Arrays.asList("hsqldb"));

                TransformationContext transformationContext = new TransformationContext(modelName);
                transformationContext.put(esmModel);

                Esm2PsmWork esm2PsmWork = new Esm2PsmWork(transformationContext, calculateEsm2PsmTransformationScriptURI());
                esmModel.saveEsmModel(esmSaveArgumentsBuilder().file(new File(MODEL_DESTINATION, ESM_MODEL_NAME)).build());

                WorkFlow workflow = aNewSequentialFlow().execute(esm2PsmWork).build();
                WorkFlowEngine workFlowEngine = aNewWorkFlowEngine().build();
                WorkReport workReport = workFlowEngine.run(workflow);

                if (!WorkStatus.COMPLETED.equals(workReport.getStatus())) {
                    log.error("Esm2Psm transformation failed: ", workReport.getError());
                    fail();
                }

                Optional<PsmModel> psmModel = transformationContext.getByClass(PsmModel.class);
                assertTrue(psmModel.isPresent());
                psmModel.get().savePsmModel(psmSaveArgumentsBuilder().file(new File(PSM_MODEL_FILE)));

                PsmDefaultWorkflow defaultWorkflow = new PsmDefaultWorkflow(
                        DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                                .psmModelSourceURI(new File(PSM_MODEL_FILE).toURI())
                                .modelName(modelName)
                                .ignoreAsm2sdk(true)
                                .ignoreAsm2Openapi(!GENERATE_SWAGGER)
                                .ignorePsm2MeasureTrace(true)
                                .ignoreAsm2OpenapiTrace(true)
                                .ignoreEsm2PsmTrace(true)
                                .validateModels(true)
                                .dialectList(DIALECT_LIST));

                workReport = defaultWorkflow.startDefaultWorkflow();

                if (!WorkStatus.COMPLETED.equals(workReport.getStatus())) {
                    log.error("PsmDefaultWorkflow failed: ", workReport.getError());
                    fail();
                }

                saveModels(defaultWorkflow.getTransformationContext(), new File(MODEL_DESTINATION), DIALECT_LIST);

            } else {
                log.warn(format("Deployment of %s is disabled", modelName));
            }
        } catch (IOException e) {
            fail("Unable to save model", e);
        } catch (EsmValidationException | ScriptExecutionException | URISyntaxException e) {
            fail("Esm model is not valid", e);
        } catch (PsmValidationException e) {
            fail("Psm model is not valid", e);
        }
    }

    /**
     * Create EsmModel from namespaceElements, run syntactic and semantic tests then save it to a file
     *
     * @param modelName         EsmModel's name
     * @param namespaceElements EsmModel's model elements
     * @param log               logger for syntactic and semantic tests
     */
    @NonNull
    static void build(String modelName, final List<NamespaceElement> namespaceElements, final Logger log) {
        build(modelName, namespaceElements, log, true);
    }

    /**
     * Makes the first element of the string lowercase
     *
     * @param s source string
     * @return returns s with first element as lowercase
     */
    @NonNull
    static String toLowerFirst(String s) {
        return s.substring(0, 1).toLowerCase() + s.substring(1);
    }

    /////////////////////////////////////////
    // DATA MEMBER CREATORS /////////////////

    /**
     * Create mandatory DataMember
     *
     * @param name     new DataMember's name
     * @param dataType new DataMember's datatype
     * @return Returns new DataMember
     */
    @NonNull
    static DataMember createMandatoryAttribute(String name, FlatPrimitiveType dataType) {
        return DataMemberBuilder.create()
                .withName(name)
                .withRequired(true)
                .withMemberType(STORED)
                .withDataType(dataType)
                .build();
    }

    /**
     * Create a non-mandatory DataMember
     *
     * @param name     new DataMember's name
     * @param dataType new DataMember's datatype
     * @return Returns new DataMember
     */
    @NonNull
    static DataMember createNonMandatoryAttribute(String name, FlatPrimitiveType dataType) {
        return DataMemberBuilder.create()
                .withName(name)
                .withMemberType(STORED)
                .withDataType(dataType)
                .build();
    }

    /**
     * Create derived DataMember
     *
     * @param name             new DataMember's name
     * @param dataType         new DataMember's datatype
     * @param getterExpression new DataMember's getterExpression
     * @return Returns new DataMember
     */
    @NonNull
    static DataMember createDerivedAttribute(String name, FlatPrimitiveType dataType, String getterExpression) {
        return DataMemberBuilder.create()
                .withName(name)
                .withDataType(dataType)
                .withMemberType(DERIVED)
                .withGetterExpression(getterExpression)
                .build();
    }

    /**
     * Create mapped DataMember
     *
     * @param binding DataMember's binding
     * @param name    DataMember's name. if empty, binding's name will be used with "mapped_" prefix
     * @return Returns new mapped DataMember
     */
    @NonNull
    static DataMember createMappedAttribute(DataMember binding, String name) {
        final String usedName = (name.isEmpty()) ? "mapped_" + binding.getName() : name;
        return DataMemberBuilder.create()
                .withName(usedName)
                .withMemberType(MAPPED)
                .withBinding(binding)
                .withDataType(binding.getDataType())
                .withRequired(binding.isRequired())
                .build();
    }

    // DATA MEMBER CREATORS
    /////////////////////////////////////////
    // ENTITY CREATORS

    /**
     * Create EntityTypeBuilder for new EntityType
     *
     * @param name    new EntityType's name
     * @param parents new EntityType's parents (optional)
     * @return Returns EntityTypeBuilder for new EntityType mapped to itself
     */
    @NonNull
    static EntityTypeBuilder createEntity(String name, final EntityType... parents) {
        final EntityType entityType = EntityTypeBuilder.create()
                .withName(name)
                .withGeneralizations(stream(parents).map(e -> GeneralizationBuilder.create().withTarget(e).build()).collect(toSet()))
                .build();
        entityType.setMapping(MappingBuilder.create().withTarget(entityType).build());
        return EntityTypeBuilder.use(entityType);
    }

    /**
     * Create EntityTypeBuilder for new EntityType with mandatory String attribute
     *
     * @param name    new EntityType's name
     * @param parents new EntityType's parents (optional)
     * @return Returns EntityTypeBuilder for new EntityType with mandatory String attribute, mapped to itself
     */
    @NonNull
    static EntityTypeBuilder createEntityWithStringAttribute(String name, final EntityType... parents) {
        return createEntity(name, parents)
                .withAttributes(createMandatoryAttribute(STRING_ATTRIBUTE_NAME, STRING));
    }

    /**
     * Create EntityTypeBuilder for new EntityType with mandatory Integer attribute
     *
     * @param name    new EntityType's name
     * @param parents new EntityType's parents (optional)
     * @return Returns EntityTypeBuilder for new EntityType with mandatory Integer attribute, mapped to itself
     */
    @NonNull
    static EntityTypeBuilder createEntityWithIntegerAttribute(String name, final EntityType... parents) {
        return createEntity(name, parents)
                .withAttributes(createMandatoryAttribute(INTEGER_ATTRIBUTE_NAME, INTEGER));
    }

    // ENTITY CREATORS
    /////////////////////////////////////////
    // TRANSFER OBJECT CREATORS

    /**
     * Create TransferObjectTypeBuilder for new MappedTransferObject
     *
     * @param mapping new MappedTransferObject's mapping
     * @param parents new MappedTransferObject's parents (mixin, optional)
     * @param name    new MappedTransferObject's name (if empty, mapping targets name is used with "Transfer" prefix)
     * @return Returns TransferObjectTypeBuilder for new MappedTransferObject with mapping to an EntityType
     */
    @NonNull
    static TransferObjectTypeBuilder createMappedTransferObject(final EntityType mapping, final String name, final TransferObjectType... parents) {
        return TransferObjectTypeBuilder.create()
                .withName(name.isEmpty() ? "Transfer" + mapping.getName() : name)
                .withGeneralizations(
                        stream(parents).map(e -> GeneralizationBuilder.create().withTarget(e).build()).collect(toSet()))
                .withMapping(MappingBuilder.create().withTarget(mapping).build());
    }

    /**
     * Create TransferObjectTypeBuilder for new MappedTransferObject
     *
     * @param mapping new MappedTransferObject's mapping
     * @param parents new MappedTransferObject's parents (mixin, optional)
     * @return Returns TransferObjectTypeBuilder for new MappedTransferObject with mapping to an EntityType
     */
    @NonNull
    static TransferObjectTypeBuilder createMappedTransferObject(final EntityType mapping, final TransferObjectType... parents) {
        return createMappedTransferObject(mapping, "", parents);
    }

    /**
     * Create TransferObjectTypeBuilder for new MappedTransferObject
     *
     * @param mapTarget new MappedTransferObject's mapping
     * @param parents   new MappedTransferObject's parents (mixin, optional)
     * @param name      new MappedTransferObject's name (if empty, mapping target's name is used with "Transfer" prefix)
     * @return Returns TransferObjectTypeBuilder for new MappedTransferObject with mapping to an EntityType and its attributes
     */
    @NonNull
    static TransferObjectTypeBuilder createMappedTransferObjectWithMappedAttributes(final EntityType mapTarget,
                                                                                    final String name,
                                                                                    final TransferObjectType... parents) {
        return createMappedTransferObject(mapTarget, name, parents)
                .withAttributes(
                        mapTarget.getAttributes().stream()
                                .map(attribute -> DataMemberBuilder.create()
                                        .withName(attribute.getName())
                                        .withBinding(attribute)
                                        .withRequired(attribute.isRequired())
                                        .withMemberType(MAPPED)
                                        .withDataType(attribute.getDataType())
                                        .withGetterExpression(attribute.getDefaultExpression())
                                        .build())
                                .collect(toSet()));
    }

    /**
     * Create TransferObjectTypeBuilder for new MappedTransferObject
     *
     * @param mapTarget new MappedTransferObject's mapping
     * @param parents   new MappedTransferObject's parents (mixin, optional)
     * @return Returns TransferObjectTypeBuilder for new MappedTransferObject with mapping to an EntityType and its attributes
     */
    @NonNull
    static TransferObjectTypeBuilder createMappedTransferObjectWithMappedAttributes(final EntityType mapTarget,
                                                                                    final TransferObjectType... parents) {
        return createMappedTransferObjectWithMappedAttributes(mapTarget, "", parents);
    }

    // TRANSFER OBJECT CREATORS
    /////////////////////////////////////////
    // RELATION CREATORS

    enum Crud {CREATE, UPDATE, DELETE}

    /**
     * Create relation defined access to target TransferObjectType
     *
     * @param target           Access' target
     * @param getterExpression Access' getterExpressions
     * @param crud             Optional CRUD operations (Create, Update, Delete)
     * @return Returns new relation defined access to target TransferObjectType with optional CRUD operations
     */
    @NonNull
    static Access createRelationDefinedAccessTo(final TransferObjectType target, final String getterExpression, final Crud... crud) {
        final Collection<Crud> crudSet = ImmutableSet.copyOf(crud);
        return AccessBuilder.create()
                .withName(ACCESS_PREFIX + target.getName())
                .withTarget(target)
                .withLower(0)
                .withUpper(-1)
                .withCreateable(crudSet.contains(CREATE))
                .withUpdateable(crudSet.contains(UPDATE))
                .withDeleteable(crudSet.contains(DELETE))
                .withTargetDefinedCRUD(false)
                .withGetterExpression(getterExpression)
                .build();
    }

    /**
     * Create relation defined access to target TransferObjectType
     *
     * @param target Access' target
     * @param crud   Optional CRUD operations (Create, Update, Delete)
     * @return Returns new relation defined access to target TransferObjectType with optional CRUD operations
     */
    @NonNull
    static Access createRelationDefinedAccessTo(final TransferObjectType target, final Crud... crud) {
        return createRelationDefinedAccessTo(target, "", crud);
    }

    /**
     * Create relation defined accesses to target TransferObjectType
     *
     * @param target           Access' targets
     * @param getterExpression Access' getterExpressions
     * @param crud             Optional CRUD operations (Create, Update, Delete) for all targets
     * @return Returns new relation defined accesses to target TransferObjectTypes with optional CRUD operations
     */
    @NonNull
    static Collection<Access> createRelationDefinedAccessTo(final Collection<TransferObjectType> target,
                                                            final String getterExpression,
                                                            final Crud... crud) {
        return target.stream()
                .map(t -> createRelationDefinedAccessTo(t, getterExpression, crud))
                .collect(toSet());
    }

    /**
     * Create relation defined accesses to target TransferObjectType
     *
     * @param target Access' targets
     * @param crud   Optional CRUD operations (Create, Update, Delete) for all targets
     * @return Returns new relation defined accesses to target TransferObjectTypes with optional CRUD operations
     */
    @NonNull
    static Collection<Access> createRelationDefinedAccessTo(final Collection<TransferObjectType> target, final Crud... crud) {
        return createRelationDefinedAccessTo(target, "", crud);
    }

    /**
     * Create target defined accesses to target TransferObjectType
     *
     * @param target Access' targets
     * @return Returns new target defined accesses to target TransferObjectTypes
     */
    @NonNull
    static Collection<Access> createTargetDefinedAccessTo(final Collection<TransferObjectType> target) {
        return target.stream()
                .map(t -> AccessBuilder.create()
                        .withName(ACCESS_PREFIX + t.getName())
                        .withTarget(t)
                        .withLower(0)
                        .withUpper(-1)
                        .withTargetDefinedCRUD(true)
                        .build())
                .collect(toSet());
    }

    /**
     * Create new OneWayRelationMember mapped to a OneWayRelationMember
     *
     * @param binding      new OneWayRelationMember's binding
     * @param target       new OneWayRelationMember's target
     * @param relationKind new OneWayRelationMember's relationKind
     * @return Returns new OneWayRelationMember mapped to a OneWayRelationMember
     */
    @NonNull
    static OneWayRelationMember createMappedRelation(OneWayRelationMember binding, TransferObjectType target, RelationKind relationKind) {
        return createMappedRelation(toLowerFirst(target.getName()), binding, target, relationKind);
    }

    /**
     * Create new OneWayRelationMember mapped to a OneWayRelationMember
     *
     * @param name         new OneWayRelationMember's name
     * @param binding      new OneWayRelationMember's binding
     * @param target       new OneWayRelationMember's target
     * @param relationKind new OneWayRelationMember's relationKind
     * @return Returns new OneWayRelationMember mapped to a OneWayRelationMember
     */
    @NonNull
    static OneWayRelationMember createMappedRelation(String name, OneWayRelationMember binding, TransferObjectType target, RelationKind relationKind) {
        return OneWayRelationMemberBuilder.create()
                .withName(name)
                .withTarget(target)
                .withBinding(binding)
                .withMemberType(MAPPED)
                .withRelationKind(relationKind)
                .withLower(binding.getLower())
                .withUpper(binding.getUpper())
                .withTargetDefinedCRUD(binding.isTargetDefinedCRUD())
                .withDeleteable(binding.isDeleteable())
                .withUpdateable(binding.isUpdateable())
                .withCreateable(binding.isCreateable())
                .withGetterExpression(binding.getGetterExpression())
                .withRangeType(binding.getRangeType())
                .withRangeExpression(binding.getRangeExpression())
                .build();
    }

    /**
     * Create new OneWayRelationMember mapped to a TwoWayRelationMember's part
     *
     * @param binding      new OneWayRelationMember's binding
     * @param target       new OneWayRelationMember's target
     * @param relationKind new OneWayRelationMember's relationKind
     * @return Returns new OneWayRelationMember mapped to a TwoWayRelationMember's part
     */
    @NonNull
    static OneWayRelationMember createMappedRelation(final TwoWayRelationMember binding,
                                                     final TransferObjectType target,
                                                     RelationKind relationKind) {
        return OneWayRelationMemberBuilder.create()
                .withName(toLowerFirst(target.getName()))
                .withTarget(target)
                .withBinding(binding)
                .withMemberType(MAPPED)
                .withRelationKind(relationKind)
                .withLower(binding.getLower())
                .withUpper(binding.getUpper())
                .withTargetDefinedCRUD(binding.isTargetDefinedCRUD())
                .withDeleteable(binding.isDeleteable())
                .withUpdateable(binding.isUpdateable())
                .withCreateable(binding.isCreateable())
                .build();
    }

    // RELATION CREATORS
    /////////////////////////////////////////
    // OPERATION CREATORS

    @AllArgsConstructor
    static class IOParameter {
        public static final String INPUT = "input";
        public static final String OUTPUT = "output";

        final Parameter input;
        final Parameter output;
    }

    /**
     * Create new IOParameter for an Operation
     * It includes an input and output parameter with the same cardinality and target
     *
     * @param ioTarget input and output's target
     * @param lower    input and output's lower cardinality
     * @param upper    input and output's upper cardinality
     * @return Returns new IOParameter for an Operation
     */
    @NonNull
    static IOParameter createIOParameter(final TransferObjectType ioTarget, int lower, int upper) {
        return new IOParameter(
                ParameterBuilder.create()
                        .withName(INPUT)
                        .withTarget(ioTarget)
                        .withLower(lower)
                        .withUpper(upper)
                        .build(),
                ParameterBuilder.create()
                        .withName(OUTPUT)
                        .withTarget(ioTarget)
                        .withLower(lower)
                        .withUpper(upper)
                        .build());
    }

    // OPERATION CREATORS ///////////////////
    /////////////////////////////////////////

}
