package hu.blackbelt.judo.services.dispatcher.osgi;

/*-
 * #%L
 * JUDO Services Dispatcher (for OSGi runtime)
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

import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.framework.ServiceReference;
import org.osgi.util.tracker.ServiceTracker;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

@Slf4j
public class FunctionTracker extends ServiceTracker<Function, Function> {

    private static final String JUDO_MODEL_NAME = "judo.model.name";
    private static final String OPERATION_NAME = "operation.name";
    private static final String SCRIPT_FLAG = "script";

    private String modelName;
    private Consumer<BindParameters> bind;
    private Consumer<BindParameters> unbind;

    FunctionTracker(Consumer<BindParameters> bind,
                    Consumer<BindParameters> unbind,
                    BundleContext bundleContext,
                    final String modelName) throws InvalidSyntaxException {
        super(bundleContext, bundleContext.createFilter("(&(&(" + Constants.OBJECTCLASS + "=" + Function.class.getName() + ")(" + JUDO_MODEL_NAME + "=" + modelName+ "))(" + OPERATION_NAME+ "=" + modelName + ".*))"), null);
        this.modelName = modelName;
        this.bind = bind;
        this.unbind = unbind;
    }

    @Override
    public Function addingService(ServiceReference<Function> serviceReference) {
        Function instance = super.addingService(serviceReference);
        if (instance != null) {
            final String operationName = (String) serviceReference.getProperty(OPERATION_NAME);
            final String modelName = (String) serviceReference.getProperty(JUDO_MODEL_NAME);
            final boolean script = Boolean.parseBoolean((String) serviceReference.getProperty(SCRIPT_FLAG));
            if (operationName == null) {
                log.warn("Unknown operation of function: {}", instance.getClass().getName());
            }
            if (Objects.equals(modelName, this.modelName)) {
                bind.accept(BindParameters.builder().instance(instance).operationName(operationName).script(script).build());
            } else {
                log.debug("Function is not bound (it is in {}, not in {})", modelName, this.modelName);
            }
        }
        return instance;
    }

    @Override
    public void removedService(ServiceReference<Function> serviceReference, Function instance) {
        final String operationName = (String) serviceReference.getProperty(OPERATION_NAME);
        final boolean script = Boolean.parseBoolean((String) serviceReference.getProperty(SCRIPT_FLAG));
        unbind.accept(BindParameters.builder().instance(instance).operationName(operationName).script(script).build());
        super.removedService(serviceReference, instance);
    }

    @Override
    public void modifiedService(ServiceReference<Function> serviceReference,
                                Function instance) {
        super.modifiedService(serviceReference, instance);
    }

    @Builder
    public static class BindParameters {
        String operationName;
        Function instance;
        boolean script;
    }
}
