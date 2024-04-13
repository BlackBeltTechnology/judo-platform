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
import hu.blackbelt.judo.runtime.core.MetricsCollector;
import hu.blackbelt.judo.runtime.core.dispatcher.DefaultMetricsCollector;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventAdmin;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Map;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = DefaultMetricsCollectorComponent.Config.class)
public class DefaultMetricsCollectorComponent<ID> {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Enable (JUDO) framework metrics", description = "Collect metrics related to (JUDO) framework", type = AttributeType.BOOLEAN)
        boolean enabled() default false;

        @AttributeDefinition(name = "Verbose", description = "Log all extra metrics (i.e. total execution time/script)", type = AttributeType.BOOLEAN)
        boolean verbose() default false;

        @AttributeDefinition(name = "JUDO model name")
        String judo_model_name();
    }

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    Context context;

    @Reference(policyOption = ReferencePolicyOption.GREEDY, cardinality = ReferenceCardinality.OPTIONAL)
    EventAdmin eventAdmin;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        final String hostAddress;
        final String hostName;
        try {
            hostAddress = InetAddress.getLocalHost().getHostAddress();
            hostName = InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            throw new RuntimeException(e);
        }

        MetricsCollector defaultMetricsCollector = DefaultMetricsCollector.<ID>builder()
                .context(context)
                .metricsConsumer((metrics) -> {
                    if (eventAdmin != null) {
                        metrics.entrySet().stream()
                                .filter(e -> config.verbose() || !e.getKey().startsWith("_"))
                                .forEach(entry -> {
                                    final Map<String, Object> data = new HashMap<>();
                                    data.put("type", "judo");
                                    data.put("model", config.judo_model_name());
                                    try {
                                        data.put("hostAddress", hostAddress);
                                        data.put("hostName", hostName);
                                    } catch (Exception e) {
                                        // nothing to do
                                    }
                                    data.put("metric", entry.getKey());
                                    data.put("count", entry.getValue().longValue());

                                    final Event event = new Event("decanter/collect/judo", data);
                                    eventAdmin.postEvent(event);
                                });
                    }
                })
                .enabled(config.enabled())
                .verbose(config.verbose())
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                MetricsCollector.class,
                defaultMetricsCollector,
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
