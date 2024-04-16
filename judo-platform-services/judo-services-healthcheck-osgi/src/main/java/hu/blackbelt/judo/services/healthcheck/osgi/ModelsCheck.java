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

import lombok.SneakyThrows;
import org.apache.felix.hc.api.HealthCheck;
import org.apache.felix.hc.api.Result;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.Arrays;
import java.util.Collection;
import java.util.TreeSet;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = ModelsCheck.Config.class)
public class ModelsCheck implements HealthCheck {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "HealthCheck Name")
        String hc_name() default "ModelsCheck";

        @AttributeDefinition(name = "HealthCheck Tags")
        String[] tc_tags() default {"platform"};

        @AttributeDefinition(required = false, name = "HealthCheck MBean")
        String hc_mbean_name();

        @AttributeDefinition(name = "modelName")
        String modelName();

        @AttributeDefinition(name = "keycloakEnabled")
        boolean keycloakEnabled() default false;

        @AttributeDefinition(name = "liquibaseEnabled")
        boolean liquibaseEnabled() default true;

        @AttributeDefinition(name = "expressionEnabled")
        boolean expressionEnabled() default true;

        @AttributeDefinition(name = "measureEnabled")
        boolean measureEnabled() default true;

    }

    private static final Collection<String> MANDATORY_MODELS = Arrays.asList(
            "hu.blackbelt.judo.meta.asm.runtime.AsmModel",
            //"hu.blackbelt.judo.meta.openapi.runtime.OpenapiModel",
            "hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel"
    );

    private static final String TRACE_MODEL_NAME = "hu.blackbelt.judo.tatami.core.TransformationTrace";
    private static final Collection<String> MANDATORY_TRANSFORMATION_TRACES = Arrays.asList(
            "asm2rdbms"
    );

    private static final Collection<String> KEYCLOAK_MODELS = Arrays.asList(
            "hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel"
    );

    private static final Collection<String> EXPRESSION_MODELS = Arrays.asList(
            "hu.blackbelt.judo.meta.expression.runtime.ExpressionModel"
    );

    private static final Collection<String> MEASURE_MODELS = Arrays.asList(
            "hu.blackbelt.judo.meta.measure.runtime.MeasureModel"
    );

    private static final Collection<String> LIQUIBASE_MODELS = Arrays.asList(
            "hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel"
    );

    private static final Collection<String> KEYCLOAK_TRANSFORMATION_TRACES = Arrays.asList(
            "asm2keycloak"
    );

    private BundleContext context;
    private String modelName;
    private boolean keycloakEnabled;
    private boolean liquibaseEnabled;

    private boolean expressionEnabled;

    private boolean measureEnabled;

    @Activate
    void start(final BundleContext context, final Config config) {
        this.context = context;
        modelName = config.modelName();
        keycloakEnabled = config.keycloakEnabled();
        liquibaseEnabled = config.liquibaseEnabled();
        expressionEnabled = config.expressionEnabled();
        measureEnabled = config.measureEnabled();
    }

    @Deactivate
    void stop() {
        context = null;
    }

    @Override
    public Result execute() {
        final Collection<String> modelsToCheck = new TreeSet<>(MANDATORY_MODELS);
        final Collection<String> tracesToCheck = new TreeSet<>(MANDATORY_TRANSFORMATION_TRACES);

        if (keycloakEnabled) {
            modelsToCheck.addAll(checkModels(KEYCLOAK_MODELS));
            tracesToCheck.addAll(checkTransformationTraces(KEYCLOAK_TRANSFORMATION_TRACES));
        }

        if (expressionEnabled) {
            modelsToCheck.addAll(checkModels(EXPRESSION_MODELS));
        }

        if (expressionEnabled) {
            modelsToCheck.addAll(checkModels(MEASURE_MODELS));
        }

        if (liquibaseEnabled) {
            modelsToCheck.addAll(checkModels(LIQUIBASE_MODELS));
        }

        try {
            final Collection<String> missingModels = checkModels(modelsToCheck);
            final Collection<String> missingTraces = checkTransformationTraces(tracesToCheck);

            if (missingModels.isEmpty() && missingTraces.isEmpty()) {
                return new Result(Result.Status.OK, "All models are active");
            } else {
                return new Result(Result.Status.TEMPORARILY_UNAVAILABLE, "Missing models: " + missingModels + "; Missing traces: " + missingTraces);
            }
        } catch (Exception ex) {
            return new Result(Result.Status.HEALTH_CHECK_ERROR, "Failed to check model/transformation trace", ex);
        }
    }

    @SneakyThrows
    private Collection<String> checkModels(final Collection<String> models) {
        final Collection<String> missingModels = new TreeSet<>();
        for (final String model : models) {
            final ServiceReference[] serviceReferences = context.getServiceReferences(model, "(name=" + modelName + ")");
            if (serviceReferences == null || serviceReferences.length == 0) {
                missingModels.add(model);
            }
        }
        return missingModels;
    }

    @SneakyThrows
    private Collection<String> checkTransformationTraces(final Collection<String> traces) {
        final Collection<String> missingTraces = new TreeSet<>();
        for (final String trace : traces) {
            final ServiceReference[] serviceReferences = context.getServiceReferences(TRACE_MODEL_NAME, "(&(modelName=" + modelName + ")(traceName=" + trace + "))");
            if (serviceReferences == null || serviceReferences.length == 0) {
                missingTraces.add(trace);
            }
        }
        return missingTraces;
    }
}
