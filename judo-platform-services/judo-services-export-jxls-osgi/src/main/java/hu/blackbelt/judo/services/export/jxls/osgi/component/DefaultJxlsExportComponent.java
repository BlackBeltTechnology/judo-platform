package hu.blackbelt.judo.services.export.jxls.osgi.component;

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

import hu.blackbelt.judo.runtime.core.PlatformTimeZone;
import hu.blackbelt.judo.runtime.core.dispatcher.Export;
import hu.blackbelt.judo.runtime.core.export.JxlsExport;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = DefaultJxlsExportComponent.Config.class)
public class DefaultJxlsExportComponent {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Zone ID", description = "Time zone of exported timestamps, default time zone of the JVM is used if it is empty")
        String zoneId() default "";
    }

    ServiceRegistration<Export> serviceRegistration = null;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {

        JxlsExport jxlsExport = new JxlsExport(PlatformTimeZone.resolve(config.zoneId()));

        serviceRegistration = componentContext.getBundleContext().registerService(
                Export.class,
                jxlsExport,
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
