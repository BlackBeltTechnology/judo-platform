package hu.blackbelt.judo.services.model.bundle.deployer;

/*-
 * #%L
 * JUDO Services Model Bundle Deployer
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExtractor;
import hu.blackbelt.judo.meta.expression.builder.jql.asm.AsmJqlExtractor;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.jql.runtime.JqlParser;
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.openapi.runtime.OpenapiModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.services.model.bundle.deployer.traces.Asm2KeycloakTransformationTrace;
import hu.blackbelt.judo.services.model.bundle.deployer.traces.Asm2RdbmsTransformationTrace;
import hu.blackbelt.judo.services.model.bundle.deployer.traces.Psm2AsmTransformationTrace;
import hu.blackbelt.judo.services.model.bundle.deployer.traces.Psm2MeasureTransformationTrace;
import lombok.Getter;
import org.osgi.framework.Bundle;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.*;

import static com.pivovarit.function.ThrowingConsumer.sneaky;
import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.LoadArguments.asmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.loadAsmModel;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.loadEsmModel;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.LoadArguments.expressionLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.loadExpressionModel;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.LoadArguments.keycloakLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.loadKeycloakModel;
import static hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel.LoadArguments.liquibaseLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel.loadLiquibaseModel;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.LoadArguments.measureLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.loadMeasureModel;
import static hu.blackbelt.judo.meta.openapi.runtime.OpenapiModel.LoadArguments.openapiLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.openapi.runtime.OpenapiModel.loadOpenapiModel;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.LoadArguments.psmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.loadPsmModel;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.LoadArguments.rdbmsLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.buildRdbmsModel;
import static hu.blackbelt.judo.meta.rdbmsDataTypes.support.RdbmsDataTypesModelResourceSupport.registerRdbmsDataTypesMetamodel;
import static hu.blackbelt.judo.meta.rdbmsNameMapping.support.RdbmsNameMappingModelResourceSupport.registerRdbmsNameMappingMetamodel;
import static hu.blackbelt.judo.meta.rdbmsRules.support.RdbmsTableMappingRulesModelResourceSupport.registerRdbmsTableMappingRulesMetamodel;
import static hu.blackbelt.judo.services.model.bundle.deployer.traces.Asm2RdbmsTransformationTrace.fromModelsAndTrace;

@Getter
public class BundleModelHolder {
    public static final String ASM_2_JAXRSAPI = "asm2jaxrsapi";
    public static final String SCRIPT_2_OPERATION = "script2operation";
    public static final String ASM_2_SDK_INTERNAL = "asm2sdk-internal";
    public static final String ASM_2_SDK_SDK = "asm2sdk-sdk";
    Optional<EsmModel> esmModel = Optional.empty();
    Optional<PsmModel> psmModel = Optional.empty();
    Optional<AsmModel> asmModel = Optional.empty();
    Optional<MeasureModel> measureModel = Optional.empty();
    Optional<ExpressionModel> expressionModel = Optional.empty();
    Map<String, RdbmsModel> rdbmsModels = new HashMap<>();
    Map<String, LiquibaseModel> liquibaseModels = new HashMap<>();
    Optional<OpenapiModel> openapiModel = Optional.empty();
    Optional<KeycloakModel> keycloakModel = Optional.empty();
    Optional<InputStream> scriptOperationBundle = Optional.empty();
    Optional<InputStream> jaxrsApiBundle = Optional.empty();
    Optional<InputStream> sdkInternalBundle = Optional.empty();
    Optional<InputStream> sdkBundle = Optional.empty();

    Optional<Psm2AsmTransformationTrace> psm2AsmTransformationTrace = Optional.empty();
    Optional<Psm2MeasureTransformationTrace> psm2MeasureTransformationTrace = Optional.empty();
    Map<String, Asm2RdbmsTransformationTrace> asm2RdbmsTransformationTraces = new HashMap<>();
    Optional<Asm2KeycloakTransformationTrace> asm2KeycloakTransformationTrace = Optional.empty();


    public BundleModelHolder(String modelName, String version, Bundle bundle, List<String> dialectList) throws IOException {
        loadModelsFromBundle(modelName, version, bundle, dialectList);
    }

    private void loadModelsFromBundle(String modelName, String version, Bundle bundle, List<String> dialectList) throws IOException {

        // Dummy init. Without it there is exception on first rest call.
        // Why? Who the fuck knows. Some guice black magic.
        try {
            JqlParser parser = new JqlParser();
            parser.parseString("");
        } catch (Exception e) {
        }

        getStreamFromBundle(bundle, "model/" + modelName + "-esm.model")
                .ifPresent(sneaky(is ->
                        esmModel = Optional.of(loadEsmModel(esmLoadArgumentsBuilder()
                                .inputStream(is)))
        ));

        getStreamFromBundle(bundle, "model/" + modelName + "-psm.model")
                .ifPresent(sneaky(is ->
                        psmModel = Optional.of(loadPsmModel(psmLoadArgumentsBuilder()
                                .inputStream(is)))
        ));

        getStreamFromBundle(bundle, "model/" + modelName + "-asm.model")
                .ifPresent(sneaky(is ->
                        asmModel = Optional.of(loadAsmModel(asmLoadArgumentsBuilder()
                                .inputStream(is)))
        ));

        if (esmModel.isPresent()) {
            modelName = esmModel.get().getName();
            version = esmModel.get().getVersion();
        }

        if (psmModel.isPresent()) {
            modelName = psmModel.get().getName();
            version = psmModel.get().getVersion();
        }

        if (asmModel.isPresent()) {
            modelName = asmModel.get().getName();
            version = asmModel.get().getVersion();
        }

        String finalModelName = modelName;
        String finalVersion = version;

        getStreamFromBundle(bundle, "model/" + modelName + "-" + "psm2asm.model")
                .ifPresent(sneaky(is -> {
                    if (asmModel.isPresent() && psmModel.isPresent()) {
                        psm2AsmTransformationTrace = Optional.of(Psm2AsmTransformationTrace.fromModelsAndTrace(
                                finalModelName,
                                psmModel.get(),
                                asmModel.get(),
                                is));
                    }
                }
        ));

        getStreamFromBundle(bundle, "model/" + modelName + "-measure.model")
                .ifPresent(sneaky(is ->
                        measureModel = Optional.of(loadMeasureModel(measureLoadArgumentsBuilder()
                                .name(finalModelName)
                                .version(finalVersion)
                                .inputStream(is)))
        ));

        getStreamFromBundle(bundle, "model/" + modelName + "-" + "psm2measure.model")
                .ifPresent(sneaky(is -> {
                    if (psmModel.isPresent() && measureModel.isPresent()) {
                        psm2MeasureTransformationTrace = Optional.of(Psm2MeasureTransformationTrace.fromModelsAndTrace(
                                finalModelName,
                                psmModel.get(),
                                measureModel.get(),
                                is));
                    }
                }
        ));

        getStreamFromBundle(bundle, "model/" + modelName + "-expression.model")
                .ifPresent(sneaky(is ->
                        expressionModel = Optional.of(loadExpressionModel(expressionLoadArgumentsBuilder()
                                .name(finalModelName)
                                .version(finalVersion)
                                .inputStream(is)))
        ));

        if (asmModel.isPresent() && measureModel.isPresent() && expressionModel.isPresent()) {
            JqlExtractor jqlExtractor = new AsmJqlExtractor(
                    asmModel.get().getResourceSet(),
                    measureModel.get().getResourceSet(),
                    expressionModel.get().getResourceSet());
            jqlExtractor.extractExpressions();
        }

        getStreamFromBundle(bundle, "model/" + modelName + "-openapi.model")
                .ifPresent(sneaky(is ->
                        openapiModel = Optional.of(loadOpenapiModel(openapiLoadArgumentsBuilder()
                                .name(finalModelName)
                                .version(finalVersion)
                                .inputStream(is)))
        ));

        getStreamFromBundle(bundle, "model/" + modelName + "-keycloak.model")
                .ifPresent(sneaky(is ->
                        keycloakModel = Optional.of(loadKeycloakModel(keycloakLoadArgumentsBuilder()
                                .name(finalModelName)
                                .version(finalVersion)
                                .inputStream(is)))
        ));


        getStreamFromBundle(bundle, "model/" + modelName + "-" + "asm2keycloak.model")
                .ifPresent(sneaky(is -> {
                    if (asmModel.isPresent() && keycloakModel.isPresent()) {
                        asm2KeycloakTransformationTrace = Optional.of(Asm2KeycloakTransformationTrace.fromModelsAndTrace(
                                finalModelName,
                                asmModel.get(),
                                keycloakModel.get(),
                                is));
                    }
                }
        ));

        for (String dialect : dialectList) {
            final RdbmsModel rdbmsModel = buildRdbmsModel()
                    .build();

            // The RDBMS model resourceset have to know the mapping models
            registerRdbmsNameMappingMetamodel(rdbmsModel.getResourceSet());
            registerRdbmsDataTypesMetamodel(rdbmsModel.getResourceSet());
            registerRdbmsTableMappingRulesMetamodel(rdbmsModel.getResourceSet());

            getStreamFromBundle(bundle, "model/" + modelName + "-rdbms_" + dialect + ".model")
                    .ifPresent(sneaky(is -> {
                        rdbmsModel.loadResource(rdbmsLoadArgumentsBuilder()
                                .inputStream(is));
                        rdbmsModels.put(dialect, rdbmsModel);
                    }
            ));

            getStreamFromBundle(bundle, "model/" + modelName + "-" + "asm2rdbms_" + dialect + ".model")
                    .ifPresent(sneaky(is -> {
                        if (asmModel.isPresent()) {
                            Asm2RdbmsTransformationTrace asm2RdbmsTransformationTrace = fromModelsAndTrace(
                                    finalModelName,
                                    asmModel.get(),
                                    rdbmsModel,
                                    is);
                            asm2RdbmsTransformationTraces.put(dialect, asm2RdbmsTransformationTrace);
                        }
                    }
            ));

            getStreamFromBundle(bundle, "model/" + modelName + "-liquibase_" + dialect + ".changelog.xml")
                    .ifPresent(sneaky(is -> {
                                LiquibaseModel liquibaseModel = loadLiquibaseModel(liquibaseLoadArgumentsBuilder()
                                        .name(finalModelName)
                                        .version(finalVersion)
                                        .inputStream(is));
                                liquibaseModels.put(dialect, liquibaseModel);
                            }
                    ));
        }

        jaxrsApiBundle = getStreamFromBundleIfNotInstalled(bundle, modelName, ASM_2_JAXRSAPI);
        scriptOperationBundle = getStreamFromBundleIfNotInstalled(bundle, modelName, SCRIPT_2_OPERATION);
        sdkInternalBundle = getStreamFromBundleIfNotInstalled(bundle, modelName, ASM_2_SDK_INTERNAL);
        sdkBundle = getStreamFromBundleIfNotInstalled(bundle, modelName, ASM_2_SDK_SDK);
    }

    private Optional<InputStream> getStreamFromBundleIfNotInstalled(Bundle bundle, String name, String postfix) throws IOException {
        if (!isBundleAlreadyInstalled(bundle, name, postfix)) {
            return getStreamFromBundle(bundle, getArtifactPathInBundle(name, postfix));
        } else {
            return Optional.empty();
        }
    }

    private String getArtifactPathInBundle(String modelName, String postfix) {
        return "model/" + modelName + "-" + postfix + ".jar";
    }

    private boolean isBundleAlreadyInstalled(Bundle bundle, String name, String symbolicPostfix) {
        return Arrays.stream(bundle.getBundleContext().getBundles())
                .filter(b -> b.getSymbolicName().equals(name + "-" + symbolicPostfix)).findFirst().isPresent();
    }


    private Optional<InputStream> getStreamFromBundle(Bundle bundle, String name) throws IOException {
        URL url = bundle.getResource(name);
        if (url == null) {
            return Optional.empty();
        } else {
            return Optional.of(url.openStream());
        }
    }
}
