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
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.openapi.runtime.OpenapiModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.osgi.utils.osgi.api.BundleCallback;
import hu.blackbelt.osgi.utils.osgi.api.BundleTrackerManager;
import hu.blackbelt.osgi.utils.osgi.api.BundleUtil;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventAdmin;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
@Designate(ocd = ModelBundleTracker.TrackerConfig.class)
public class ModelBundleTracker {

    public static final String MODELS = "Judo-Models";
    public static final String NAME = "name";
    public static final String VERSION = "version";

    @ObjectClassDefinition(name = "Model Bundle Tracker")
    public @interface TrackerConfig {
        @AttributeDefinition(
                name = "Dialects",
                description = "Dialects which are search for"
        )
        String dialects() default "";
    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    EventAdmin eventAdmin;

    @Reference
    BundleTrackerManager bundleTrackerManager;

    Map<String, BundleModelRegistrations> modelRegistrations = new ConcurrentHashMap<>();

    Map<String, BundleModelHolder> models = new HashMap<>();

    TrackerConfig config;
    List<String> dialects;

    ComponentContext componentContext;

    @Activate
    public void activate(final ComponentContext componentContext, final TrackerConfig trackerConfig) {
        this.config = trackerConfig;
        this.componentContext = componentContext;
        this.dialects = Arrays.stream(
                trackerConfig.dialects().split(","))
                .map(s -> s.trim())
                .collect(Collectors.toList());
        bundleTrackerManager.registerBundleCallback(this.getClass().getName(),
                new ModelRegisterCallback(componentContext.getBundleContext()),
                new ModelUnregisterCallback(),
                new ModelBundlePredicate());
    }

    @Deactivate
    public void deactivate(final ComponentContext componentContext) {
        bundleTrackerManager.unregisterBundleCallback(this.getClass().getName());
    }

    private static class ModelBundlePredicate implements Predicate<Bundle> {
        @Override
        public boolean test(Bundle trackedBundle) {
            return BundleUtil.hasHeader(trackedBundle, MODELS);
        }
    }

    private class ModelRegisterCallback implements BundleCallback {

        BundleContext bundleContext;

        public ModelRegisterCallback(BundleContext bundleContext) {
            this.bundleContext = bundleContext;
        }

        @Override
        public void accept(Bundle trackedBundle) {
            List<Map<String, String>> entries = BundleUtil.getHeaderEntries(trackedBundle, MODELS);

            for (Map<String, String> params : entries) {
                String key = params.get(NAME);
                String modelVersion = params.get(VERSION);
                if (modelRegistrations.containsKey(key)) {
                    log.error("Model already loaded: " + key);
                } else {
                    eventAdmin.postEvent(createEvent(key, null, "DEPLOY"));
                    try {
                        if (modelVersion == null) {
                            modelVersion = trackedBundle.getVersion().toString();
                        }
                        if (modelVersion == null || modelVersion.trim().equals("")) {
                            modelVersion = "1.0.0." + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + "_SNAPSHOT";
                        } else if (modelVersion.endsWith(".SNAPSHOT")) {
                            modelVersion = modelVersion.replace(".SNAPSHOT", "." +
                                    new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + "_SNAPSHOT");
                        }

                        BundleModelHolder bundleModelHolder = new BundleModelHolder(key, modelVersion, trackedBundle, dialects);
                        models.put(key, bundleModelHolder);

                        BundleModelRegistrations bundleModelRegistration = new BundleModelRegistrations(componentContext.getBundleContext());
                        bundleModelRegistration.registerModels(bundleModelHolder);
                        modelRegistrations.put(key, bundleModelRegistration);

                    } catch (Exception e) {
                        log.error("Could not load model: " + params.get(NAME) + " from bundle: " + trackedBundle.getBundleId(), e);
                    }
                }
            }
        }

        @Override
        public Thread process(Bundle bundle) {
            return null;
        }
    }

    private class ModelUnregisterCallback implements BundleCallback {

        @Override
        public void accept(Bundle trackedBundle) {
            List<Map<String, String>> entries = BundleUtil.getHeaderEntries(trackedBundle, MODELS);
            for (Map<String, String> params : entries) {
                String key = params.get(NAME);
                eventAdmin.postEvent(createEvent(key, null, "UNDEPLOY"));

                if (models.containsKey(key)) {
                    BundleModelRegistrations bundleModelRegistrations = modelRegistrations.get(key);
                    BundleModelHolder bundleModelHolder = models.get(key);

                    if (bundleModelRegistrations != null && bundleModelHolder != null) {
                        log.info("Unregistering models: " + models.get(key));
                        bundleModelRegistrations.unregisterModels(bundleModelHolder);
                        modelRegistrations.remove(key);
                        models.remove(key);
                    }
                } else {
                    log.error("Models are not registered: " + key);
                }
            }
        }

        @Override
        public Thread process(Bundle bundle) {
            return null;
        }
    }

    private Event createEvent(String modelName, String sourceModelType, String eventType) {
        final Map<String, Object> props = new TreeMap<>();
        props.put("modelName", modelName);
        props.put("eventType", eventType);
        if (sourceModelType != null) {
            props.put("sourceModelType", sourceModelType);
        }

        return new Event("hu/blackbelt/judo/Event/MODEL_CHANGED", props);
    }
}
