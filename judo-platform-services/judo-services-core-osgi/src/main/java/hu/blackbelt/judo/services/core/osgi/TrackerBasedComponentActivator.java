package hu.blackbelt.judo.services.core.osgi;

/*-
 * #%L
 * JUDO Services Core (for OSGi runtime)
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

import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.*;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.osgi.util.tracker.ServiceTracker;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, reference = {
        @Reference(name = "trackerBasedComponentConfigurators", service = TrackerBasedComponentConfigurator.class,
                cardinality = ReferenceCardinality.AT_LEAST_ONE, policyOption = ReferencePolicyOption.GREEDY,
                // Static would rebuild this component, and delete and create all its configurations, for every new
                // configurator. When a model was there already, components got lost that way (JNG-6575).
                policy = ReferencePolicy.DYNAMIC,
                bind = "addTrackerBasedComponentConfigurator", unbind = "removeTrackerBasedComponentConfigurator"
        )
})
@Designate(ocd = TrackerBasedComponentActivator.Config.class)
@Slf4j
public class TrackerBasedComponentActivator<T> {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Type of tracked components")
        String sourceType();

        @AttributeDefinition(name = "Property key for name of tracked components")
        String sourceNamePropertyKey() default DEFAULT_SOURCE_NAME_PROPERTY_KEY;

        @AttributeDefinition(name = "Additive filters")
        String filter();

    }

    private String sourceType;
    private String sourceNamePropertyKey;

    public static final String CREATED_BY = ".__createdBy";
    public static final String SOURCE_TYPE_PROPERTY_KEY = "source.type";
    public static final String FILTER = "filter";

    public static final String DEFAULT_SOURCE_NAME_PROPERTY_KEY = "name";
    public static final String DEFAULT_TARGET_NAME_PROPERTY_KEY = "judo.model.name";

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    ConfigurationAdmin configAdmin;

    private ServiceTracker<T, T> sourceTracker;

    private final Collection<TrackerBasedComponentConfigurator<T>> trackerBasedComponentConfigurators = ConcurrentHashMap.newKeySet();
    private final Map<String, T> installedInstances = new ConcurrentHashMap<>();
    private final Map<String, Dictionary<String, Object>> installedProperties = new ConcurrentHashMap<>();

    private final Collection<RegisteredComponent> registeredComponents = ConcurrentHashMap.newKeySet();

    @Activate
    @SneakyThrows
    void start(final BundleContext bundleContext, final Config config) {
        sourceType = config.sourceType();
        sourceNamePropertyKey = config.sourceNamePropertyKey();
        String filter = "(" + Constants.OBJECTCLASS + "=" + config.sourceType() + ")";
        if (config.filter() != null) {
            filter = "(&" + filter + "(" + config.filter() + ")" + ")";
        }
        sourceTracker = new SourceTracker(bundleContext, bundleContext.createFilter(filter));
        sourceTracker.open(true);
    }

    @Deactivate
    void stop() {
        if (sourceTracker != null) {
            sourceTracker.close();
        }
        sourceTracker = null;
        sourceNamePropertyKey = null;
        sourceType = null;
        registeredComponents.forEach(c -> unregisterManagedComponent(c.getName(), c.getTargetNamePropertyKey(), c.getPid()));
        registeredComponents.clear();
    }

    // Models and configurators arrive in any order and from several threads. The lock makes sure that each pair of them
    // is set up once, and that a configurator is still usable while it is torn down.

    public synchronized void addTrackerBasedComponentConfigurator(final TrackerBasedComponentConfigurator<T> configurator) {
        if (log.isTraceEnabled()) {
            log.trace("Adding component configurator: {}", configurator.getClass().getName());
        }
        if (trackerBasedComponentConfigurators.add(configurator)) {
            installedInstances.forEach((name, instance) -> setUp(name, instance, configurator));
        }
    }

    public synchronized void removeTrackerBasedComponentConfigurator(final TrackerBasedComponentConfigurator<T> configurator) {
        if (log.isTraceEnabled()) {
            log.trace("Removing component configurator: {}", configurator.getClass().getName());
        }
        if (trackerBasedComponentConfigurators.remove(configurator)) {
            installedInstances.forEach((name, instance) -> tearDown(name, instance, configurator));
        }
    }

    public synchronized void install(final String name, final T instance, Dictionary<String, Object> properties) {
        if (log.isTraceEnabled()) {
            log.trace("Installing dependencies of {} [{}]", sourceType, name);
        }
        uninstall(name); // a new model may be registered before the old one with the same name is gone
        installedInstances.put(name, instance);
        installedProperties.put(name, properties);
        trackerBasedComponentConfigurators.forEach(configurator -> setUp(name, instance, configurator));
    }

    public synchronized void uninstall(final String name) {
        if (log.isTraceEnabled()) {
            log.trace("Uninstalling dependencies of {} [{}]", sourceType, name);
        }
        final T instance = installedInstances.remove(name);
        installedProperties.remove(name);
        if (instance != null) {
            trackerBasedComponentConfigurators.forEach(configurator -> tearDown(name, instance, configurator));
        }
    }

    /** Uninstalls the instance, unless another one has taken over its name. */
    synchronized void uninstall(final String name, final T instance) {
        if (installedInstances.get(name) == instance) {
            uninstall(name);
        }
    }

    private void setUp(final String name, final T instance, final TrackerBasedComponentConfigurator<T> configurator) {
        configurator.registerCustomServices(name, instance);
        configurator.getPIDs(instance).forEach(pid ->
                registerManagedComponent(name, configurator.getTargetNamePropertyKey(pid), pid, configurator.getAdditionalProperties(pid, name, instance, installedProperties.get(name))));
    }

    private void tearDown(final String name, final T instance, final TrackerBasedComponentConfigurator<T> configurator) {
        configurator.getPIDs(instance).forEach(pid ->
                unregisterManagedComponent(name, configurator.getTargetNamePropertyKey(pid), pid));
        configurator.unregisterCustomServices(name);
    }

    public void registerManagedComponent(final String name, final String targetNamePropertyKey, final String pid, final Map<String, Object> extraProps) {
        log.debug("Registering managed component {} (dependency of {} [{}])", new Object[]{pid, sourceType, name});

        registeredComponents.add(new RegisteredComponent(name, targetNamePropertyKey, pid));

        final Dictionary<String, Object> props = new Hashtable<>(extraProps.entrySet().stream()
                .filter(e -> e.getValue() != null)
                .collect(Collectors.toMap(e -> e.getKey(), e -> e.getValue())));

        props.put(CREATED_BY, this.getClass().getName());
        props.put(targetNamePropertyKey, name);

        final Configuration configuration;
        try {
            configuration = configAdmin.createFactoryConfiguration(pid.replaceAll("-.*$", ""), "?");
            configuration.update(props);
        } catch (IOException e) {
            log.error("Failed to add managed component {}", pid, e);
        }
    }

    public void unregisterManagedComponent(final String name, final String targetNamePropertyKey, final String pid) {
        log.debug("Unregistering managed component {} (dependency of {} [{}])", new Object[]{pid, sourceType, name});
        try {
            final Configuration[] cfgsToDelete = configAdmin.listConfigurations("(&(service.factoryPid=" + pid
                    + ")(" + targetNamePropertyKey + "="
                    + name + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))");

            if (cfgsToDelete != null) {
                for (final Configuration c : cfgsToDelete) {
                    c.delete();
                }
            }
            registeredComponents.removeIf(c -> Objects.equals(name, c.getName()) && Objects.equals(targetNamePropertyKey, c.getTargetNamePropertyKey()) && Objects.equals(pid, c.getPid()));
        } catch (InvalidSyntaxException | IOException ex) {
            log.error("Failed to remove managed component {}", pid, ex);
        }
    }

    public class SourceTracker extends ServiceTracker<T, T> {
        public SourceTracker(final BundleContext context, final Filter filter) throws InvalidSyntaxException {
            super(context, filter, null);
        }

        @Override
        public T addingService(final ServiceReference<T> serviceReference) {
            T instance = super.addingService(serviceReference);
            if (serviceReference.getProperty(sourceNamePropertyKey) != null) {
                String modelName = serviceReference.getProperty(sourceNamePropertyKey).toString();
                Dictionary<String, Object> props = new Hashtable<>();
                Arrays.stream(serviceReference.getPropertyKeys()).forEach(e -> props.put(e, serviceReference.getProperty(e)));
                install(modelName, instance, props);
            }
            return instance;
        }

        @Override
        public void removedService(final ServiceReference<T> serviceReference, final T service) {
            if (serviceReference.getProperty(sourceNamePropertyKey) != null) {
                String modelName = serviceReference.getProperty(sourceNamePropertyKey).toString();
                uninstall(modelName, service);
            }
            super.removedService(serviceReference, service);
        }
    }

    @Getter
    @RequiredArgsConstructor
    @EqualsAndHashCode
    @ToString
    private static class RegisteredComponent {
        @NonNull
        private final String name;

        @NonNull
        private final String targetNamePropertyKey;

        @NonNull
        private final String pid;
    }
}
