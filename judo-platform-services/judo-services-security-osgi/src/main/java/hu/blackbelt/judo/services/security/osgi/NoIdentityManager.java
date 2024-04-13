package hu.blackbelt.judo.services.security.osgi;

/*-
 * #%L
 * JUDO Services Security (for OSGi runtime)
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

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentConfigurator;
import lombok.extern.slf4j.Slf4j;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        TrackerBasedComponentActivator.SOURCE_TYPE_PROPERTY_KEY + "=hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel"
})
@Slf4j
public class NoIdentityManager implements TrackerBasedComponentConfigurator<AsmModel> {

    private static final Map<String, Collection<String>> PIDS = ImmutableMap.<String, Collection<String>>builder()
            .put(IdentityManagerReady.class.getName(), Collections.emptySet())
            .build();

    @Override
    public Collection<String> getPIDs(AsmModel instance) {
        return PIDS.keySet();
    }
}
