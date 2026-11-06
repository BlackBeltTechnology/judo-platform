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

import com.google.common.collect.Maps;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.tatami.asm2query.PersistedQueryModel;
import hu.blackbelt.judo.tatami.core.TransformationTrace;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.BundleException;
import org.osgi.framework.ServiceRegistration;

import java.io.InputStream;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Map;

import static com.google.common.base.Preconditions.checkState;
import static hu.blackbelt.judo.services.model.bundle.deployer.AnsiColor.yellow;

@Slf4j
public class BundleModelRegistrations {

    /**
     * Service property of the {@link PersistedQueryModel} service: the model name, the key every model service carries
     * ({@code name}); {@code QueryFactoryComponent} selects the artifact of its model by it.
     */
    public static final String PERSISTED_QUERY_MODEL_NAME = "name";
    /** Service property: SHA-256 hex of the ASM model file the bundle was loaded with. */
    public static final String ASM_DIGEST = "asmDigest";
    /** Service property: SHA-256 hex of the measure model file, {@code none} when the bundle has no measure model. */
    public static final String MEASURE_DIGEST = "measureDigest";
    /** Service property: SHA-256 hex of the expression model file the bundle was loaded with. */
    public static final String EXPRESSION_DIGEST = "expressionDigest";

    Map<Object, ServiceRegistration> serviceRegistrationMap = Maps.newConcurrentMap();
    Map<Object, Bundle> bundleRegistrationMap = Maps.newConcurrentMap();

    final BundleContext bundleContext;

    public BundleModelRegistrations(BundleContext bundleContext) {
        this.bundleContext = bundleContext;
    }

    public <T> void registerModel(T o, Dictionary<String, ?> props) {
        log.info(yellow("Registering model: {}"), o);
        ServiceRegistration<?> modelServiceRegistration =
                bundleContext.registerService((Class<T>) o.getClass(), o, props);
        serviceRegistrationMap.put(o, modelServiceRegistration);
    }

    public <T> void unregisterModel(T o) {
        log.info(yellow("Unregistering model: {}"), o);
        checkState(serviceRegistrationMap.containsKey(o), "The model is not registered");
        try {
            serviceRegistrationMap.get(o).unregister();
        } catch (IllegalStateException e) {
            if (!e.getMessage().startsWith("Service already unregistered")) {
                throw e;
            }
        } catch (Exception e) {
            log.error("Could not unregister model: " + o);
        }
    }

    public void registerTrace(TransformationTrace trace) {
        log.info(yellow("Registering trace model: {} {}"), trace.getModelName() + " " + trace.getTransformationTraceName());

        Dictionary<String, Object> props = new Hashtable<>();
        props.put("modelName", trace.getModelName());
        props.put("traceName", trace.getTransformationTraceName());

        ServiceRegistration<?> modelServiceRegistration =
                bundleContext.registerService(TransformationTrace.class, trace, props);
        serviceRegistrationMap.put(trace, modelServiceRegistration);
    }

    public void unregisterTrace(TransformationTrace trace) {
        log.info(yellow("Unregistering trace model: {} {}"), trace.getModelName() + " " + trace.getTransformationTraceName());
        checkState(serviceRegistrationMap.containsKey(trace), "The trace model is not registered");
        try {
            serviceRegistrationMap.get(trace).unregister();
        } catch (IllegalStateException e) {
            if (!e.getMessage().startsWith("Service already unregistered")) {
                throw e;
            }
        } catch (Exception e) {
            log.error("Could not unregister trace: " + trace);
        }
    }

    public void registerURLAsBundle(InputStream inputStream) {
        log.info(yellow("Installing stream as bundle: {}") , inputStream.toString());
        try {
            Bundle installedBundle = bundleContext.installBundle(this.getClass().getName() + "_" + inputStream.toString(), inputStream);
            installedBundle.start();
            bundleRegistrationMap.put(inputStream, installedBundle);
        } catch (BundleException ex) {
            log.error("Unable to register bundle: {}", this.getClass().getName() + "_" + inputStream, ex);
        }
    }

    public void unregisterInputStream(InputStream inputStream) {
        log.info(yellow("Unregistering bundle: {}"), inputStream.toString());
        if (bundleRegistrationMap.containsKey(inputStream)) {
            try {
                bundleRegistrationMap.get(inputStream).uninstall();
            } catch (RuntimeException | BundleException e) {
                log.error("Could not unregister bundle: " + inputStream.toString());
            }
        }
    }

    /**
     * Registers the locator of the persisted query model. The digests of the model files the bundle was loaded with travel
     * as service properties: the artifact is only usable together with them, so a bundle without the artifact has no
     * service (and no digests are needed, the query model is built).
     */
    public void registerPersistedQueryModel(PersistedQueryModel persistedQueryModel, BundleModelHolder holder) {
        final Dictionary<String, Object> props = new Hashtable<>();
        props.put(PERSISTED_QUERY_MODEL_NAME, persistedQueryModel.getName());
        if (holder.getAsmDigest() != null) {
            props.put(ASM_DIGEST, holder.getAsmDigest());
        }
        if (holder.getMeasureDigest() != null) {
            props.put(MEASURE_DIGEST, holder.getMeasureDigest());
        }
        if (holder.getExpressionDigest() != null) {
            props.put(EXPRESSION_DIGEST, holder.getExpressionDigest());
        }
        registerModel(persistedQueryModel, props);
    }

    public void unregisterPersistedQueryModel(PersistedQueryModel persistedQueryModel) {
        unregisterModel(persistedQueryModel);
    }

    public void registerAsmModel(AsmModel asmModel) {
        registerModel(asmModel, asmModel.toDictionary());
    }

    public void unregisterAsmModel(AsmModel asmModel) {
        unregisterModel(asmModel);
    }

    public void registerMeasureModel(MeasureModel measureModel) {
        registerModel(measureModel, measureModel.toDictionary());
    }

    public void unregisterMeasureModel(MeasureModel measureModel) {
        unregisterModel(measureModel);
    }


    public void registerRdbmsModel(RdbmsModel rdbmsModel) {
        registerModel(rdbmsModel, rdbmsModel.toDictionary());
    }

    public void unregisterRdbmsModel(RdbmsModel rdbmsModel) {
        unregisterModel(rdbmsModel);
    }

    public void registerExpressionModel(ExpressionModel expressionModel) {
        registerModel(expressionModel, expressionModel.toDictionary());
    }

    public void unregisterExpressionModel(ExpressionModel expressionModel) {
        unregisterModel(expressionModel);
    }


    public void registerLiquibaseModel(LiquibaseModel liquibaseModel) {
        registerModel(liquibaseModel, liquibaseModel.toDictionary());
    }

    public void unregisterLiquibaseModel(LiquibaseModel liquibaseModel) {
        unregisterModel(liquibaseModel);
    }

    public void registerKeycloakModel(KeycloakModel keycloakModel) {
        registerModel(keycloakModel, keycloakModel.toDictionary());
    }

    public void unregisterKeycloakModel(KeycloakModel keycloakModel) {
        unregisterModel(keycloakModel);
    }

    public void registerBundleStream(InputStream bundleStream) {
        registerURLAsBundle(bundleStream);
    }

    public void unregisterBundleStream(InputStream bundleStream) {
        unregisterInputStream(bundleStream);
    }


    @SneakyThrows
    public void registerModels(BundleModelHolder bundleModelHolder) {
        // First: QueryFactoryComponent has an optional static reference to it, which has to be satisfied before the model
        // services (and so the component) activate.
        bundleModelHolder.getPersistedQueryModel().ifPresent(p -> registerPersistedQueryModel(p, bundleModelHolder));
        bundleModelHolder.getAsmModel().ifPresent(this::registerAsmModel);
        bundleModelHolder.getMeasureModel().ifPresent(this::registerMeasureModel);
        bundleModelHolder.getExpressionModel().ifPresent(this::registerExpressionModel);
        bundleModelHolder.getKeycloakModel().ifPresent(this::registerKeycloakModel);
        for (String dialect : bundleModelHolder.getRdbmsModels().keySet()) {
            registerRdbmsModel(bundleModelHolder.getRdbmsModels().get(dialect));
            if (bundleModelHolder.getLiquibaseModels().containsKey(dialect)) {
                registerLiquibaseModel(bundleModelHolder.getLiquibaseModels().get(dialect));
            }
            if (bundleModelHolder.getAsm2RdbmsTransformationTraces().containsKey(dialect)) {
                registerTrace(bundleModelHolder.getAsm2RdbmsTransformationTraces().get(dialect));
            }
        }
        bundleModelHolder.getAsm2KeycloakTransformationTrace().ifPresent(this::registerTrace);

        bundleModelHolder.getScriptOperationBundle().ifPresent(this::registerBundleStream);
    }

    @SneakyThrows
    public void unregisterModels(BundleModelHolder bundleModelHolder) {
        bundleModelHolder.getScriptOperationBundle().ifPresent(this::unregisterBundleStream);
        bundleModelHolder.getAsm2KeycloakTransformationTrace().ifPresent(this::unregisterTrace);

        for (String dialect : bundleModelHolder.getRdbmsModels().keySet()) {
            if (bundleModelHolder.getLiquibaseModels().containsKey(dialect)) {
                unregisterLiquibaseModel(bundleModelHolder.getLiquibaseModels().get(dialect));
            }
            if (bundleModelHolder.getAsm2RdbmsTransformationTraces().containsKey(dialect)) {
                unregisterTrace(bundleModelHolder.getAsm2RdbmsTransformationTraces().get(dialect));
            }
            unregisterRdbmsModel(bundleModelHolder.getRdbmsModels().get(dialect));
        }
        bundleModelHolder.getKeycloakModel().ifPresent(this::unregisterKeycloakModel);
        bundleModelHolder.getExpressionModel().ifPresent(this::unregisterExpressionModel);
        bundleModelHolder.getMeasureModel().ifPresent(this::unregisterMeasureModel);
        bundleModelHolder.getAsmModel().ifPresent(this::unregisterAsmModel);
        // Last: the component has to be gone before it, a static reference going away would re-activate it.
        bundleModelHolder.getPersistedQueryModel().ifPresent(this::unregisterPersistedQueryModel);
    }
}
