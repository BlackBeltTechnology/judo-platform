package hu.blackbelt.judo.services.healthcheck.osgi;

/*-
 * #%L
 * JUDO Services Healthcheck (for OSGi runtime)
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

import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.healthcheck.jmx.StatusTracker;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.framework.ServiceReference;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.annotations.*;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventConstants;
import org.osgi.service.event.EventHandler;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.osgi.util.tracker.ServiceTracker;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = EventConstants.EVENT_TOPIC + "=" + HealthCheckActivator.MODEL_CHANGED_EVENT)
@Designate(ocd = HealthCheckActivator.Config.class)
@Slf4j
public class HealthCheckActivator implements EventHandler {
    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Target model dataSource name", type = AttributeType.STRING)
        String targetDatasourceModelName() default "";

        @AttributeDefinition(name = "Enable health check JMX")
        boolean enableJMX() default false;

        @AttributeDefinition(name = "Security provider")
        String securityProvider();

        @AttributeDefinition(name = "Identity management enabled")
        boolean identityManagementEnabled() default true;

        @AttributeDefinition(name = "User manager enabled")
        boolean userManagerEnabled() default true;

        @AttributeDefinition(name = "Skip required SDK Operations check enabled")
        boolean skipMissingSdkOperationsCheck() default false;

        @AttributeDefinition(name = "fonts", description = "Coma separated names of font to be used. When not set " +
                "predifned fonts are used")
        String bannerFonts() default "";

        @AttributeDefinition(name = "hslStart", description = "HSL color in <hue>,<saturation>,<lightness> form. When not set random is used.")
        String bannerHslStart() default "";

        @AttributeDefinition(name = "hslEnd", description = "HSL color in <hue>,<saturation>,<lightness> form. When not set random is used.")
        String bannerHslEnd() default "";

        @AttributeDefinition(name = "bannerEnabled", description = "When it is set color banner is displayed")
        boolean bannerEnabled() default true;

    }

    public static final String MODEL_CHANGED_EVENT = "hu/blackbelt/judo/Event/MODEL_CHANGED";

    public static final String MODEL_NAME_KEY = "modelName";
    public static final String SOURCE_MODEL_TYPE_KEY = "sourceModelType";
    public static final String EVENT_TYPE_KEY = "eventType";

    public static final String CREATED_BY = ".__createdBy";

    private static final String SECURITY_PROVIDER_KEYCLOAK = "keycloak";

    public enum EventType {
        DEPLOY, UNDEPLOY
    }

    private static final String MODEL_FILTER = "(|(objectClass=hu.blackbelt.judo.meta.asm.runtime.AsmModel)" +
            "(objectClass=hu.blackbelt.judo.meta.psm.runtime.PsmModel)(objectClass=hu.blackbelt.judo.meta.esm.runtime.EsmModel))";

    private static final Collection<Class> HEALTH_CHECK_PIDS = Arrays.asList(
            ModelsCheck.class,
            PlatformComponentsCheck.class,
            OperationsCheck.class,
            JaxRsApplicationListener.class,
            ApplicationListener.class,
            StatusTracker.class
    );

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    ConfigurationAdmin configAdmin;

    private boolean enableJXM;
    private String securityProvider;
    private boolean identityManagementEnabled;
    private boolean userManagerEnabled;
    private boolean skipMissingSdkOperationsCheck;

    private final Collection<String> registered = ConcurrentHashMap.newKeySet();

    private Config config;

    private ServiceTracker<Object, String> modelTracker;

    private final Map<ServiceReference<?>, String> modelServices = new HashMap<>();

    private boolean active;

    @Activate
    void start(final BundleContext context, final Config config) throws InvalidSyntaxException {
        enableJXM = config.enableJMX();
        securityProvider = config.securityProvider();
        identityManagementEnabled = config.identityManagementEnabled();
        userManagerEnabled = config.userManagerEnabled();
        skipMissingSdkOperationsCheck = config.skipMissingSdkOperationsCheck();
        this.config = config;

        synchronized (this) {
            active = true;
        }

        // The DEPLOY event is sent once, before the model services are there. When it came before this component, only the
        // services tell about the model (JNG-6575).
        modelTracker = new ServiceTracker<>(context, FrameworkUtil.createFilter(MODEL_FILTER), null) {
            @Override
            public String addingService(final ServiceReference<Object> reference) {
                final String modelName = (String) reference.getProperty("name");
                if (modelName != null) {
                    modelAdded(reference, modelName);
                }
                return modelName;
            }

            @Override
            public void removedService(final ServiceReference<Object> reference, final String modelName) {
                modelRemoved(reference, modelName);
            }
        };
        modelTracker.open(true);
    }

    @Deactivate
    void stop() {
        synchronized (this) {
            active = false;
        }
        modelTracker.close();
        synchronized (this) {
            registered.forEach(modelName -> unregisterHealthCheck(modelName));
        }
    }

    private synchronized void modelAdded(final ServiceReference<?> reference, final String modelName) {
        modelServices.put(reference, modelName);
        registerHealthCheck(modelName);
    }

    private synchronized void modelRemoved(final ServiceReference<?> reference, final String modelName) {
        modelServices.remove(reference);
        if (!modelServices.containsValue(modelName)) {
            unregisterHealthCheck(modelName);
        }
    }

    /** Events of different threads have no order: while a model service is there, its removal ends the checks, not the event. */
    private synchronized void modelUndeployed(final String modelName) {
        if (!modelServices.containsValue(modelName)) {
            unregisterHealthCheck(modelName);
        }
    }

    @Override
    public void handleEvent(final Event event) {
        final String modelName = (String) event.getProperty(MODEL_NAME_KEY);
        final EventType eventType = EventType.valueOf((String) event.getProperty(EVENT_TYPE_KEY));

        switch (eventType) {
            case DEPLOY:
                log.info("Deployed model: {}", modelName);
                registerHealthCheck(modelName);
                break;
            case UNDEPLOY:
                log.info("Undeployed model: {}", modelName);
                modelUndeployed(modelName);
                break;
        }
    }

    private Collection<Class> getPids(final String modelName) {
        final Collection<Class> pids = new HashSet<>(HEALTH_CHECK_PIDS);

        if (config.targetDatasourceModelName().equals(modelName)) {
            pids.removeAll(HEALTH_CHECK_PIDS);
        }

        return pids;
    }

    /** An event, the start of this component and the model service can all ask for the same model. */
    private synchronized void registerHealthCheck(final String modelName) {
        if (!active || !registered.add(modelName)) {
            return;
        }

        final Collection<Class> failed = new HashSet<>();
        getPids(modelName).forEach(pid -> {
            final Configuration configuration;
            try {
                final Dictionary<String, Object> props = new Hashtable<>();
                props.put("hc.name", pid.getSimpleName());
                props.put("hc.tags", modelName);
                if (enableJXM) {
                    props.put("hc.mbean.name", pid.getSimpleName() + "_" + modelName);
                }
                props.put("modelName", modelName);
                props.put(CREATED_BY, this.getClass().getName());

                if (ModelsCheck.class.equals(pid)) {
                    props.put("keycloakEnabled", SECURITY_PROVIDER_KEYCLOAK.equalsIgnoreCase(securityProvider) && (userManagerEnabled || identityManagementEnabled));
                    if (!config.targetDatasourceModelName().trim().isBlank() && config.targetDatasourceModelName().trim().equals(modelName)) {
                        props.put("liquibaseEnabled", true);
                        props.put("expressionEnabled", false);
                        props.put("keycloakEnabled", false);
                        props.put("measureEnabled", false);
                    } else if (config.targetDatasourceModelName().trim().isBlank()) {
                        props.put("liquibaseEnabled", true);
                        props.put("expressionEnabled", true);
                        props.put("keycloakEnabled", true);
                        props.put("measureEnabled", true);
                    } else {
                        props.put("liquibaseEnabled", false);
                        props.put("expressionEnabled", true);
                        props.put("keycloakEnabled", true);
                        props.put("measureEnabled", true);
                    }
                } else if (PlatformComponentsCheck.class.equals(pid)) {
                    props.put("openIdConfigurationProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + modelName + ")");
                    if (!config.targetDatasourceModelName().trim().isBlank() && config.targetDatasourceModelName().trim().equals(modelName)) {
                        props.put("persistenceOnly", true);
                    }
                } else if (OperationsCheck.class.equals(pid)) {
                    props.put("dispatcherFunctionProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + modelName + ")");
                    props.put("skipMissingSdkOperationsCheck", skipMissingSdkOperationsCheck);
                } else if (JaxRsApplicationListener.class.equals(pid)) {
                    props.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + modelName + ")");
                } else if (ApplicationListener.class.equals(pid)) {
                    props.put("bannerFonts", this.config.bannerFonts());
                    props.put("bannerHslStart", this.config.bannerHslStart());
                    props.put("bannerHslEnd", this.config.bannerHslEnd());
                    props.put("bannerEnabled", this.config.bannerEnabled());
                }
                configuration = configAdmin.createFactoryConfiguration(pid.getName(), "?");
                configuration.update(props);
            } catch (IOException e) {
                log.error("Failed to register health check service {}", pid.getName() + ":" + modelName, e);
                failed.add(pid);
            }
        });
        if (!failed.isEmpty()) {
            unregisterHealthCheck(modelName); // all or nothing, so that the next event or service of the model can try again
        }
    }

    private synchronized void unregisterHealthCheck(final String modelName) {
        registered.remove(modelName);
        getPids(modelName).forEach(pid -> {
            try {
                final Configuration[] cfgsToDelete = configAdmin.listConfigurations("(&(service.factoryPid=" + pid.getName() +
                        ")(modelName=" + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))");

                if (cfgsToDelete != null) {
                    for (final Configuration c : cfgsToDelete) {
                        c.delete();
                    }
                }
            } catch (InvalidSyntaxException | IOException ex) {
                log.error("Failed to unregister health check service {}", pid.getName() + ":" + modelName, ex);
            }
        });
    }
}
