package hu.blackbelt.judo.services.dispatcher.osgi.component;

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

import hu.blackbelt.judo.dispatcher.api.Context;
import hu.blackbelt.judo.runtime.core.dispatcher.VariableResolverManager;
import hu.blackbelt.judo.runtime.core.dispatcher.environment.RequestParametersVariableProvider;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
public class DefaultRequestParameterVariableVariableResolverComponent<ID> {

    public static final String CATEGORY = "REQUEST";

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    VariableResolverManager variableResolverManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    Context context;

    RequestParametersVariableProvider  requestParametersVariableResolver;

    @Activate
    public void activate(ComponentContext componentContext) {
        requestParametersVariableResolver =
                new RequestParametersVariableProvider(context);
        variableResolverManager.registerFunction(CATEGORY, requestParametersVariableResolver, false);
    }

    @Deactivate
    public void deactivate() {
        if (requestParametersVariableResolver != null && variableResolverManager != null) {
            variableResolverManager.unregisterFunction(CATEGORY);
        }
    }

}
