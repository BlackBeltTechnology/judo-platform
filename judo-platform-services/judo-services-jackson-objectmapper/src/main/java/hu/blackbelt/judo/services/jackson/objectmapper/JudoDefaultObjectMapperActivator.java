package hu.blackbelt.judo.services.jackson.objectmapper;

/*-
 * #%L
 * JUDO Services Jackson Mapper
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

import com.fasterxml.jackson.databind.ObjectMapper;
import hu.blackbelt.judo.runtime.core.jackson.ObjectMapperFactory;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.*;

import java.util.Dictionary;
import java.util.Hashtable;

@Component(immediate = true)
public class JudoDefaultObjectMapperActivator {

    ServiceRegistration<ObjectMapper> objectMapperServiceRegistration;

    @Activate
    public void activate(BundleContext bundleContext) {
        ObjectMapper mapper = ObjectMapperFactory.createObjectMapper();

        Dictionary<String, Object> properties = new Hashtable<>();
        properties.put("source", "judo-services-jackson-objectmapper");
        properties.put("type", "extended");
        objectMapperServiceRegistration = bundleContext.registerService(ObjectMapper.class, mapper, properties);
    }

    @Deactivate
    public void deactivate() {
        try {
            objectMapperServiceRegistration.unregister();
        } catch (IllegalStateException e) {
            if (!e.getMessage().startsWith("Service already unregistered")) {
                throw e;
            }
        }
    }

}
