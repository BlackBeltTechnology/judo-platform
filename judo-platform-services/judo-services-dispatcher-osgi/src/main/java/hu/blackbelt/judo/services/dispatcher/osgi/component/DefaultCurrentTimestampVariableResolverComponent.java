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

import hu.blackbelt.judo.runtime.core.dispatcher.VariableResolverManager;
import hu.blackbelt.judo.runtime.core.dispatcher.environment.CurrentTimestampProvider;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.time.ZoneId;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = DefaultCurrentTimestampVariableResolverComponent.Config.class)
public class DefaultCurrentTimestampVariableResolverComponent<ID> {

    public static final String CATEGORY = "SYSTEM";
    public static final String KEY = "current_timestamp";

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Zone ID")
        String zoneId();
    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    VariableResolverManager variableResolverManager;

    CurrentTimestampProvider currentTimestampProvider;

    private ZoneId zoneId = ZoneId.systemDefault();

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        if (config.zoneId() != null) {
            zoneId = ZoneId.of(config.zoneId());
        }

        currentTimestampProvider =
                new CurrentTimestampProvider(zoneId);
        variableResolverManager.registerSupplier(CATEGORY, KEY, currentTimestampProvider, false);
    }

    @Deactivate
    public void deactivate() {
        if (currentTimestampProvider != null && variableResolverManager != null) {
            variableResolverManager.unregisterSupplier(CATEGORY, KEY);
        }
    }

}
