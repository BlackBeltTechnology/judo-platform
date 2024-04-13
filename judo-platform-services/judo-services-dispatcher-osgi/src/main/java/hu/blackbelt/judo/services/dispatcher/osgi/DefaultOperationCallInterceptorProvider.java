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

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.dispatcher.*;
import lombok.Getter;
import lombok.NonNull;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.common.util.EList;
import org.osgi.framework.BundleContext;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.google.common.base.Preconditions.checkArgument;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class DefaultOperationCallInterceptorProvider implements OperationCallInterceptorProvider {

    @Getter
    private final EList<OperationCallInterceptor> interceptors = ECollections.asEList(new CopyOnWriteArrayList<>());

    public OperationCallInterceptorTracker operationCallInterceptorTracker;

    public static final String JUDO_MODEL_NAME = "judo.model.name";

    private BundleContext context;


    @Override
    public Collection<OperationCallInterceptor> getCallOperationInterceptors() {
        return interceptors;
    }

    @Activate
    @SneakyThrows
    protected void activate(ComponentContext componentContext) {
        this.context = componentContext.getBundleContext();

        interceptors.clear();

        operationCallInterceptorTracker = new OperationCallInterceptorTracker(
                interceptor -> bindFunction(interceptor),
                interceptor -> unbindFunction(interceptor),
                context,
                Optional.ofNullable(componentContext.getProperties().get(JUDO_MODEL_NAME))
                        .orElseThrow(() -> new IllegalArgumentException("judo.model.name property is mandatory")).toString());
        operationCallInterceptorTracker.open(true);
    }

    @Deactivate
    protected void deactivate() {
        if (operationCallInterceptorTracker != null) {
            operationCallInterceptorTracker.close();
            operationCallInterceptorTracker = null;
        }
    }

    public void bindFunction(OperationCallInterceptor instance) {
        log.debug("OperationCallInterceptor activated: {}", instance.getName());
        interceptors.add(instance);
    }

    public void unbindFunction(OperationCallInterceptor instance) {
        interceptors.removeIf(f -> Objects.equals(f, instance));
        log.debug("OperationCallInterceptor deactivated: {}", instance.getName());

    }
}
