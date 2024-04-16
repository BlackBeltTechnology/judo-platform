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

import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionProvider;
import org.apache.felix.hc.api.HealthCheck;
import org.apache.felix.hc.api.Result;
import org.eclipse.emf.ecore.EOperation;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.List;
import java.util.stream.Collectors;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = PlatformComponentsCheck.Config.class)
public class OperationsCheck implements HealthCheck {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "HealthCheck Name")
        String hc_name() default "OperationsCheck";

        @AttributeDefinition(name = "HealthCheck Tags")
        String[] tc_tags() default {"platform"};

        @AttributeDefinition(required = false, name = "HealthCheck MBean")
        String hc_mbean_name();

        @AttributeDefinition(name = "modelName")
        String modelName();

        @AttributeDefinition(name = "Skip required SDK Operations check enabled")
        boolean skipMissingSdkOperationsCheck() default false;
    }

    Config config;

    @Activate
    public void activate(Config config) {
        this.config = config;
    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY, cardinality = ReferenceCardinality.OPTIONAL)
    DispatcherFunctionProvider dispatcherFunctionProvider;

    @Override
    public Result execute() {
        if (dispatcherFunctionProvider == null) {
            return new Result(Result.Status.TEMPORARILY_UNAVAILABLE, "Waiting for dispatcher function provider");
        }

        try {
            final List<EOperation> missingScripts = dispatcherFunctionProvider.getMissingScripts();
            final List<EOperation> missingSdkOperations = dispatcherFunctionProvider.getMissingSdkOperations();

            if (missingScripts.isEmpty() && (missingSdkOperations.isEmpty())) {
                return new Result(Result.Status.OK, "All operations are active");
            } else if (!missingSdkOperations.isEmpty() && config.skipMissingSdkOperationsCheck()) {
                return new Result(Result.Status.WARN, "Missing SDK operations: " + missingSdkOperations.stream().map(o -> AsmUtils.getOperationFQName(o)).collect(Collectors.joining(",")));
            } else if (missingScripts.isEmpty() && !missingSdkOperations.isEmpty()) {
                return new Result(Result.Status.TEMPORARILY_UNAVAILABLE, "Missing SDK operations: " + missingSdkOperations.stream().map(o -> AsmUtils.getOperationFQName(o)).collect(Collectors.joining(",")));
            } else {
                return new Result(Result.Status.TEMPORARILY_UNAVAILABLE,
                        "Missing scripts: " + missingScripts.stream().map(o -> AsmUtils.getOperationFQName(o)).collect(Collectors.joining(",")) +
                        "; Missing SDK operations: " + missingSdkOperations.stream().map(o -> AsmUtils.getOperationFQName(o)).collect(Collectors.joining(",")));
            }
        } catch (Exception ex) {
            return new Result(Result.Status.HEALTH_CHECK_ERROR, "Failed to check operations", ex);
        }
    }
}
