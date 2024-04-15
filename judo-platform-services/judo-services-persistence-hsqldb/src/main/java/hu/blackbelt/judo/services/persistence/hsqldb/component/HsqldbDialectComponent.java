package hu.blackbelt.judo.services.persistence.hsqldb.component;

/*-
 * #%L
 * JUDO Services Persistence HSQLDB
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

import hu.blackbelt.judo.runtime.core.dao.rdbms.Dialect;
import hu.blackbelt.judo.runtime.core.dao.rdbms.hsqldb.HsqldbDialect;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;

import java.util.Dictionary;
import java.util.Hashtable;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE)
@NoArgsConstructor
@Slf4j
public class HsqldbDialectComponent {

    ServiceRegistration serviceRegistration;

    @Activate
    public void activate(ComponentContext componentContext) {
        HsqldbDialect hsqldbDialect = new HsqldbDialect();
        Dictionary<String, Object> properties = new Hashtable<>();
        properties.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, componentContext.getProperties().get(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY));
        serviceRegistration = componentContext.getBundleContext().registerService(
                Dialect.class,
                hsqldbDialect,
                componentContext.getProperties());
    }

    @Deactivate
    public void deactivate() {
        if (serviceRegistration != null) {
            try {
                serviceRegistration.unregister();
            } catch (Exception e) {
            }
        }
    }

}
