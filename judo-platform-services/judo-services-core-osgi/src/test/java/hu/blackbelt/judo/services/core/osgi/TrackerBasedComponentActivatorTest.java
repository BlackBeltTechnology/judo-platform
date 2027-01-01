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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Models and configurators arrive in any order; each pair is set up exactly once. */
class TrackerBasedComponentActivatorTest {

    private static final Pattern FACTORY_PID = Pattern.compile("service.factoryPid=([^)]*)");

    private final Map<Configuration, String> configurations = new ConcurrentHashMap<>();
    private final TrackerBasedComponentActivator<String> activator = new TrackerBasedComponentActivator<>();

    @BeforeEach
    void configurationAdmin() throws Exception {
        activator.configAdmin = mock(ConfigurationAdmin.class, withSettings().stubOnly());
        when(activator.configAdmin.createFactoryConfiguration(anyString(), any())).thenAnswer(call -> {
            final Configuration configuration = mock(Configuration.class);
            doAnswer(update -> configurations.put(configuration, call.getArgument(0))).when(configuration).update(any());
            doAnswer(delete -> configurations.remove(configuration)).when(configuration).delete();
            return configuration;
        });
        when(activator.configAdmin.listConfigurations(anyString())).thenAnswer(call -> {
            final Matcher pid = FACTORY_PID.matcher(call.getArgument(0));
            pid.find();
            final Configuration[] found = configurations.entrySet().stream()
                    .filter(e -> e.getValue().equals(pid.group(1))).map(Map.Entry::getKey).toArray(Configuration[]::new);
            return found.length == 0 ? null : found;
        });
    }

    private List<String> pids() {
        return configurations.values().stream().sorted().collect(Collectors.toList());
    }

    private void model() {
        activator.install("northwind", "model", new Hashtable<>());
    }

    @Test
    void configuratorBeforeTheModel() {
        final Configurator a = new Configurator("a");
        activator.addTrackerBasedComponentConfigurator(a);
        model();
        assertEquals(List.of("a"), pids());
        assertEquals(1, a.customServices.get());
    }

    @Test
    void configuratorAfterTheModelGetsItsCustomServicesToo() {
        final Configurator a = new Configurator("a");
        final Configurator b = new Configurator("b");
        activator.addTrackerBasedComponentConfigurator(a);
        model();
        final Set<Configuration> before = Set.copyOf(configurations.keySet());

        activator.addTrackerBasedComponentConfigurator(b);

        assertEquals(List.of("a", "b"), pids());
        assertEquals(1, b.customServices.get());
        assertEquals(true, configurations.keySet().containsAll(before), "configurations of the others are not created again");
    }

    @Test
    void removedConfiguratorTakesOnlyItsOwnAway() {
        final Configurator a = new Configurator("a");
        final Configurator b = new Configurator("b");
        activator.addTrackerBasedComponentConfigurator(a);
        activator.addTrackerBasedComponentConfigurator(b);
        model();
        activator.removeTrackerBasedComponentConfigurator(b);
        assertEquals(List.of("a"), pids());
        assertEquals(1, a.customServices.get());
        assertEquals(0, b.customServices.get());
    }

    @Test
    void removedModelTakesEverythingAwayAndCanComeBack() {
        final Configurator a = new Configurator("a");
        activator.addTrackerBasedComponentConfigurator(a);
        model();
        activator.uninstall("northwind");
        assertEquals(List.of(), pids());
        assertEquals(0, a.customServices.get());
        model();
        assertEquals(List.of("a"), pids());
        assertEquals(1, a.customServices.get());
    }

    @Test
    void modelReplacedBeforeTheOldOneIsGone() {
        final Configurator a = new Configurator("a");
        activator.addTrackerBasedComponentConfigurator(a);
        activator.install("northwind", "old", new Hashtable<>());
        final Set<Configuration> old = Set.copyOf(configurations.keySet());

        activator.install("northwind", "new", new Hashtable<>());
        activator.uninstall("northwind", "old");

        assertEquals(List.of("a"), pids());
        assertEquals(true, Collections.disjoint(old, configurations.keySet()), "the configuration belongs to the new model");
        assertEquals(1, a.customServices.get());
        activator.uninstall("northwind", "new");
        assertEquals(List.of(), pids());
        assertEquals(0, a.customServices.get());
    }

    @Test
    void modelAndConfiguratorsAtTheSameTime() throws Exception {
        final ExecutorService threads = Executors.newFixedThreadPool(5);
        try {
            for (int round = 0; round < 200; round++) {
                final List<Configurator> all = List.of(new Configurator("a"), new Configurator("b"), new Configurator("c"), new Configurator("d"));
                final CyclicBarrier start = new CyclicBarrier(5);
                final List<Callable<Void>> tasks = new ArrayList<>();
                all.forEach(c -> tasks.add(() -> {
                    start.await();
                    activator.addTrackerBasedComponentConfigurator(c);
                    return null;
                }));
                tasks.add(() -> {
                    start.await();
                    model();
                    return null;
                });
                for (Future<Void> task : threads.invokeAll(tasks)) {
                    task.get();
                }
                assertEquals(List.of("a", "b", "c", "d"), pids(), "round " + round);
                all.forEach(c -> assertEquals(1, c.customServices.get()));

                // and the same in the other direction
                tasks.clear();
                all.forEach(c -> tasks.add(() -> {
                    start.await();
                    activator.removeTrackerBasedComponentConfigurator(c);
                    return null;
                }));
                tasks.add(() -> {
                    start.await();
                    activator.uninstall("northwind");
                    return null;
                });
                for (Future<Void> task : threads.invokeAll(tasks)) {
                    task.get();
                }
                assertEquals(List.of(), pids(), "round " + round);
                all.forEach(c -> assertEquals(0, c.customServices.get()));
            }
        } finally {
            threads.shutdownNow();
        }
    }

    private static class Configurator implements TrackerBasedComponentConfigurator<String> {
        private final String pid;
        private final AtomicInteger customServices = new AtomicInteger();

        Configurator(final String pid) {
            this.pid = pid;
        }

        @Override
        public Collection<String> getPIDs(final String instance) {
            return List.of(pid);
        }

        @Override
        public void registerCustomServices(final String name, final String instance) {
            customServices.incrementAndGet();
        }

        @Override
        public void unregisterCustomServices(final String name) {
            customServices.decrementAndGet();
        }
    }
}
