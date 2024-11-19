package hu.blackbelt.judo.services.accessmanager.osgi.component;

/*-
 * #%L
 * JUDO Services Access Manager (for OSGi runtime)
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

import hu.blackbelt.judo.runtime.core.accessmanager.api.AuthenticationInterceptor;
import hu.blackbelt.judo.runtime.core.accessmanager.api.AuthenticationInterceptorProvider;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.ECollections;
import org.osgi.framework.BundleContext;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class DefaultAuthInterceptorProvider implements AuthenticationInterceptorProvider {

    @Getter
    private final List<AuthenticationInterceptor> interceptors = ECollections.asEList(new CopyOnWriteArrayList<>());

    public AuthenticationInterceptorTracker authenticationInterceptorTracker;

    public static final String JUDO_MODEL_NAME = "judo.model.name";

    private BundleContext context;


    @Override
    public Collection<AuthenticationInterceptor> getAuthenticationInterceptors() {
        return interceptors;
    }

    @Activate
    @SneakyThrows
    protected void activate(ComponentContext componentContext) {
        this.context = componentContext.getBundleContext();

        interceptors.clear();

        authenticationInterceptorTracker = new AuthenticationInterceptorTracker(
                interceptor -> bindFunction(interceptor),
                interceptor -> unbindFunction(interceptor),
                context,
                Optional.ofNullable(componentContext.getProperties().get(JUDO_MODEL_NAME))
                        .orElseThrow(() -> new IllegalArgumentException("judo.model.name property is mandatory")).toString());
        authenticationInterceptorTracker.open(true);
    }

    @Deactivate
    protected void deactivate() {
        if (authenticationInterceptorTracker != null) {
            authenticationInterceptorTracker.close();
            authenticationInterceptorTracker = null;
        }
    }

    public void bindFunction(AuthenticationInterceptor instance) {
        log.debug("AuthenticationInterceptor activated: {}", instance.getName());
        interceptors.add(instance);
    }

    public void unbindFunction(AuthenticationInterceptor instance) {
        interceptors.removeIf(f -> Objects.equals(f, instance));
        log.debug("AuthenticationInterceptor deactivated: {}", instance.getName());

    }
}
