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

import hu.blackbelt.judo.runtime.core.security.OpenIdConfigurationProvider;
import lombok.SneakyThrows;
import org.apache.felix.hc.api.HealthCheck;
import org.apache.felix.hc.api.Result;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = PlatformComponentsCheck.Config.class)
public class PlatformComponentsCheck implements HealthCheck {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "HealthCheck Name")
        String hc_name() default "PlatformComponentsCheck";

        @AttributeDefinition(name = "HealthCheck Tags")
        String[] tc_tags() default {"platform"};

        @AttributeDefinition(required = false, name = "HealthCheck MBean")
        String hc_mbean_name();

        @AttributeDefinition(name = "modelName")
        String modelName();

        @AttributeDefinition(name = "persistenceOnly")
        boolean persistenceOnly() default false;

    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY, cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
    volatile OpenIdConfigurationProvider openIdConfigurationProvider;

    private static final String DISPATCHER_CLASSNAME = "hu.blackbelt.judo.dispatcher.api.Dispatcher";
    private static final String JAXRS_APPLICATIONS_READY_CLASSNAME = "hu.blackbelt.judo.services.healthcheck.osgi.JaxRsApplicationsReady";
    private static final String PERSISTENCE_READY_CLASSNAME = "hu.blackbelt.judo.services.persistence.PersistenceReady";
    private static final String SCRIPTS_READY_CLASSNAME = "hu.blackbelt.judo.runtime.core.dispatcher.ScriptsReady";
    private static final String SDK_OPERATIONS_READY_CLASSNAME = "hu.blackbelt.judo.runtime.core.dispatcher.SdkOperationsReady";
    private static final String IDENTITY_MANAGER_READY_CLASSNAME = "hu.blackbelt.judo.services.security.osgi.IdentityManagerReady";
    private static final String INIT_SCRIPTS_COMPLETED_CLASSNAME = "hu.blackbelt.judo.services.job.InitScriptsCompleted";

    private BundleContext context;
    private Map<String, String> platformComponentFilters = new TreeMap<>();

    private static final String JUDO_MODEL_NAME_KEY = "judo.model.name";

    @Activate
    void start(final BundleContext context, final Config config) {
        this.context = context;
        final String modelName = config.modelName();
        platformComponentFilters.put(PERSISTENCE_READY_CLASSNAME, "(" + JUDO_MODEL_NAME_KEY + "=" + modelName + ")");

        if (!config.persistenceOnly()) {
            platformComponentFilters.put(DISPATCHER_CLASSNAME, "(" + JUDO_MODEL_NAME_KEY + "=" + modelName + ")");
            platformComponentFilters.put(JAXRS_APPLICATIONS_READY_CLASSNAME, "(" + JUDO_MODEL_NAME_KEY + "=" + modelName + ")");
            platformComponentFilters.put(SCRIPTS_READY_CLASSNAME, "(" + JUDO_MODEL_NAME_KEY + "=" + modelName + ")");
            platformComponentFilters.put(SDK_OPERATIONS_READY_CLASSNAME, "(" + JUDO_MODEL_NAME_KEY + "=" + modelName + ")");
            platformComponentFilters.put(IDENTITY_MANAGER_READY_CLASSNAME, "(" + JUDO_MODEL_NAME_KEY + "=" + modelName + ")");
            platformComponentFilters.put(INIT_SCRIPTS_COMPLETED_CLASSNAME, "(" + JUDO_MODEL_NAME_KEY + "=" + modelName + ")");
        }
    }

    @Deactivate
    void stop() {
        context = null;
    }

    @Override
    public Result execute() {
        try {
            Exception exception = null;
            final Collection<String> missingComponents = platformComponentFilters.entrySet().stream()
                    .filter(e -> !checkServiceIsAvailable(e.getKey(), e.getValue()))
                    .map(e -> e.getKey())
                    .collect(Collectors.toSet());

            if (openIdConfigurationProvider != null) {
                try {
                    openIdConfigurationProvider.ping();
                } catch (RuntimeException ex) {
                    missingComponents.add("IdentityManager");
                    exception = ex;
                }
            }

            if (missingComponents.isEmpty()) {
                return new Result(Result.Status.OK, "All platform components are active");
            } else {
                return new Result(Result.Status.TEMPORARILY_UNAVAILABLE, "Missing platform components: " + missingComponents, exception);
            }
        } catch (Exception ex) {
            return new Result(Result.Status.HEALTH_CHECK_ERROR, "Failed to check platform components", ex);
        }
    }

    @SneakyThrows
    private boolean checkServiceIsAvailable(final String clazz, final String filter) {
        final ServiceReference[] serviceReferences = context.getServiceReferences(clazz, filter);
        return serviceReferences != null && serviceReferences.length > 0;
    }
}
