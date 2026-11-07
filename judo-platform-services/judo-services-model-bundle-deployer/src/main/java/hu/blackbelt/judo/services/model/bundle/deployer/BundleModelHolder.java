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
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilderConfig;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExtractor;
import hu.blackbelt.judo.meta.expression.builder.jql.asm.AsmJqlExtractor;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.jql.runtime.JqlParser;
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.services.model.bundle.deployer.traces.Asm2KeycloakTransformationTrace;
import hu.blackbelt.judo.services.model.bundle.deployer.traces.Asm2RdbmsTransformationTrace;
import hu.blackbelt.judo.tatami.asm2query.PersistedQueryModel;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import lombok.Getter;
import lombok.SneakyThrows;
import org.osgi.framework.Bundle;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.*;

import static com.pivovarit.function.ThrowingConsumer.sneaky;
import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.LoadArguments.asmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.loadAsmModel;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.LoadArguments.expressionLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.loadExpressionModel;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.LoadArguments.keycloakLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.loadKeycloakModel;
import static hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel.LoadArguments.liquibaseLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel.loadLiquibaseModel;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.LoadArguments.measureLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.loadMeasureModel;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.LoadArguments.rdbmsLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.buildRdbmsModel;
import static hu.blackbelt.judo.meta.rdbmsDataTypes.support.RdbmsDataTypesModelResourceSupport.registerRdbmsDataTypesMetamodel;
import static hu.blackbelt.judo.meta.rdbmsNameMapping.support.RdbmsNameMappingModelResourceSupport.registerRdbmsNameMappingMetamodel;
import static hu.blackbelt.judo.meta.rdbmsRules.support.RdbmsTableMappingRulesModelResourceSupport.registerRdbmsTableMappingRulesMetamodel;
import static hu.blackbelt.judo.services.model.bundle.deployer.traces.Asm2RdbmsTransformationTrace.fromModelsAndTrace;

@Getter
public class BundleModelHolder {
    public static final String SCRIPT_2_OPERATION = "script2operation";

    Optional<AsmModel> asmModel = Optional.empty();
    Optional<MeasureModel> measureModel = Optional.empty();
    Optional<ExpressionModel> expressionModel = Optional.empty();
    Map<String, RdbmsModel> rdbmsModels = new HashMap<>();
    Map<String, LiquibaseModel> liquibaseModels = new HashMap<>();
    Optional<KeycloakModel> keycloakModel = Optional.empty();
    Optional<InputStream> scriptOperationBundle = Optional.empty();

    Map<String, Asm2RdbmsTransformationTrace> asm2RdbmsTransformationTraces = new HashMap<>();
    Optional<Asm2KeycloakTransformationTrace> asm2KeycloakTransformationTrace = Optional.empty();

    /**
     * SHA-256 hex of the complete bytes of the ASM model file as loaded, {@code null} when the bundle has no ASM model.
     * See change: persisted-query-model.
     */
    String asmDigest;

    /**
     * SHA-256 hex of the complete bytes of the measure model file as loaded,
     * {@link QueryModelPersistence#NO_DIGEST} ({@code none}) when the bundle has no measure model.
     */
    String measureDigest = QueryModelPersistence.NO_DIGEST;

    /**
     * SHA-256 hex of the complete bytes of the expression model file as loaded (before the extraction below touches the
     * in-memory model), {@code null} when the bundle has no expression model.
     */
    String expressionDigest;

    /**
     * Locator of {@code model/<name>-query.model}: a stream supplier which is never invoked here, the artifact is only
     * opened by the load-or-build decision of the query factory. Empty when the bundle has no such file.
     */
    Optional<PersistedQueryModel> persistedQueryModel = Optional.empty();

    /**
     * Creates the JQL extractor of the loaded models. A seam for tests, which capture the configuration it is given.
     */
    @FunctionalInterface
    interface JqlExtractorFactory {
        JqlExtractor create(AsmModel asmModel, MeasureModel measureModel, ExpressionModel expressionModel, JqlExpressionBuilderConfig config);
    }

    /**
     * The extraction setting of the bundle: the same one every build path of the expression model chain uses
     * (lambda scope resolution {@code false}), so over a complete {@code -expression.model} the extraction adds no bindings.
     *
     * @return builder configuration for the extractor
     */
    static JqlExpressionBuilderConfig extractionConfig() {
        final JqlExpressionBuilderConfig config = new JqlExpressionBuilderConfig();
        config.setResolveOnlyCurrentLambdaScope(false);
        return config;
    }

    private static JqlExtractor defaultExtractor(AsmModel asmModel, MeasureModel measureModel, ExpressionModel expressionModel, JqlExpressionBuilderConfig config) {
        return new AsmJqlExtractor(
                asmModel.getResourceSet(),
                measureModel.getResourceSet(),
                expressionModel.getResourceSet(),
                config);
    }

    public BundleModelHolder(String modelName, String version, Bundle bundle, List<String> dialectList) throws IOException {
        this(modelName, version, bundle, dialectList, BundleModelHolder::defaultExtractor);
    }

    BundleModelHolder(String modelName, String version, Bundle bundle, List<String> dialectList, JqlExtractorFactory extractorFactory) throws IOException {
        loadModelsFromBundle(modelName, version, bundle, dialectList, extractorFactory);
    }

    private void loadModelsFromBundle(String modelName, String version, Bundle bundle, List<String> dialectList, JqlExtractorFactory extractorFactory) throws IOException {

        // Dummy init. Without it there is exception on first rest call.
        // Why? Who the fuck knows. Some guice black magic.
        try {
            JqlParser parser = new JqlParser();
            parser.parseString("");
        } catch (Exception e) {
        }

        loadWithDigest(bundle, "model/" + modelName + "-asm.model", is ->
                loadAsmModel(asmLoadArgumentsBuilder()
                        .inputStream(is)))
                .ifPresent(loaded -> {
                    asmModel = Optional.of(loaded.model);
                    asmDigest = loaded.digest;
                });

        if (asmModel.isPresent()) {
            modelName = asmModel.get().getName();
            version = asmModel.get().getVersion();
        }

        String finalModelName = modelName;
        String finalVersion = version;

        loadWithDigest(bundle, "model/" + modelName + "-measure.model", is ->
                loadMeasureModel(measureLoadArgumentsBuilder()
                        .name(finalModelName)
                        .version(finalVersion)
                        .inputStream(is)))
                .ifPresent(loaded -> {
                    measureModel = Optional.of(loaded.model);
                    measureDigest = loaded.digest;
                });

        loadWithDigest(bundle, "model/" + modelName + "-expression.model", is ->
                loadExpressionModel(expressionLoadArgumentsBuilder()
                        .name(finalModelName)
                        .version(finalVersion)
                        .inputStream(is)))
                .ifPresent(loaded -> {
                    expressionModel = Optional.of(loaded.model);
                    expressionDigest = loaded.digest;
                });

        // The persisted query model is only located here: the stream is opened by QueryModelLoadOrBuild, never by the holder.
        final URL queryModelUrl = bundle.getResource("model/" + modelName + QueryModelPersistence.QUERY_SUFFIX);
        if (queryModelUrl != null) {
            persistedQueryModel = Optional.of(new PersistedQueryModel(finalModelName, queryModelUrl::openStream));
        }

        if (asmModel.isPresent() && measureModel.isPresent() && expressionModel.isPresent()) {
            // Lambda scope resolution false (design D4): over a complete expression model the extraction adds no bindings
            // (it appends a copy of the template roots only); a model built before persisted-query-model keeps its bindings.
            JqlExtractor jqlExtractor = extractorFactory.create(
                    asmModel.get(),
                    measureModel.get(),
                    expressionModel.get(),
                    extractionConfig());
            jqlExtractor.extractExpressions();
        }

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

        scriptOperationBundle = getStreamFromBundleIfNotInstalled(bundle, modelName, SCRIPT_2_OPERATION);
    }


    private static final class Loaded<T> {
        final T model;
        final String digest;

        Loaded(T model, String digest) {
            this.model = model;
            this.digest = digest;
        }
    }

    @FunctionalInterface
    private interface StreamLoader<T> {
        T load(InputStream inputStream) throws Exception;
    }

    /**
     * Loads a model file of the bundle and digests the complete bytes of the file while doing so: the stream is drained
     * to EOF after the model load, so a parser read-ahead cannot make the digest cover less than the file.
     */
    @SneakyThrows
    private <T> Optional<Loaded<T>> loadWithDigest(Bundle bundle, String name, StreamLoader<T> loader) {
        final Optional<InputStream> stream = getStreamFromBundle(bundle, name);
        if (stream.isEmpty()) {
            return Optional.empty();
        }
        try (QueryModelPersistence.DigestInputStream in = new QueryModelPersistence.DigestInputStream(stream.get())) {
            // The model loader may close the stream it is given: shield it, the digest still has to drain the rest of the file.
            final T model = loader.load(new FilterInputStream(in) {
                @Override
                public void close() {
                    // closed by the try-with-resources, after the digest was taken
                }
            });
            return Optional.of(new Loaded<>(model, in.digest()));
        }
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
