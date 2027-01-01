package hu.blackbelt.judo.services.healthcheck.jmx;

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

import hu.blackbelt.judo.services.healthcheck.JudoApplicationReady;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventConstants;
import org.osgi.service.event.EventHandler;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import javax.management.InstanceNotFoundException;
import javax.management.MBeanRegistrationException;
import javax.management.MBeanServer;
import javax.management.ObjectName;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Collection;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        EventConstants.EVENT_TOPIC + "=org/osgi/framework/ServiceEvent/*"
})
@Designate(ocd = StatusTracker.Config.class)
@Slf4j
public class StatusTracker implements EventHandler {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Model name")
        String modelName();
    }

    private ApplicationInfo applicationInfo;

    private ObjectName objectName;
    private MBeanServer server;
    private String modelName;

    @Activate
    @SneakyThrows
    void start(final Config config) {
        modelName = config.modelName();
        objectName = new ObjectName("hu.blackbelt.judo:type=" + modelName + ",name=Application");
        server = ManagementFactory.getPlatformMBeanServer();

        applicationInfo = new ApplicationInfo();
        server.registerMBean(applicationInfo, objectName);
    }

    @Deactivate
    void stop() {
        if (server != null) {
            try {
                server.unregisterMBean(objectName);
            } catch (InstanceNotFoundException | MBeanRegistrationException ex) {
                log.error("Unable to unregister MBean", ex);
            }
            server = null;
        }
        applicationInfo = null;
    }

    @Override
    public void handleEvent(final Event event) {
        boolean registered = event.getTopic().endsWith("/REGISTERED");
        boolean unregistered = event.getTopic().endsWith("/UNREGISTERING");

        if ((registered || unregistered) && event.getProperty("service." + Constants.OBJECTCLASS) != null) {
            final Collection<String> objectClasses = Arrays.asList((String[]) event.getProperty("service." + Constants.OBJECTCLASS));
            if (objectClasses.contains(JudoApplicationReady.class.getName()) && isOfThisModel(event)) {
                applicationInfo.setStarted(registered);
            }
        }
    }

    private boolean isOfThisModel(final Event event) {
        final ServiceReference<?> reference = (ServiceReference<?>) event.getProperty(EventConstants.SERVICE);
        return reference != null && modelName.equals(reference.getProperty("modelName"));
    }
}
