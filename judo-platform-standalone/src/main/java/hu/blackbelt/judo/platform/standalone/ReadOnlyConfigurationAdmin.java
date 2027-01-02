package hu.blackbelt.judo.platform.standalone;

/*-
 * #%L
 * JUDO Platform Standalone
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

import org.osgi.framework.Constants;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Hashtable;
import java.util.Map;

/**
 * For components that read a configuration by its name instead of getting it at their activation. As on Karaf, a name without
 * a file has a configuration without properties. Nothing can be changed.
 */
final class ReadOnlyConfigurationAdmin {

    private ReadOnlyConfigurationAdmin() {
    }

    static ConfigurationAdmin of(final Map<String, Map<String, Object>> configurations) {
        return only(ConfigurationAdmin.class, (proxy, method, arguments) -> {
            if (!method.getName().equals("getConfiguration")) {
                throw new UnsupportedOperationException("ConfigurationAdmin." + method.getName() + " is not available without Karaf");
            }
            return configuration((String) arguments[0], configurations.get(arguments[0]));
        });
    }

    private static Configuration configuration(final String pid, final Map<String, Object> properties) {
        return only(Configuration.class, (proxy, method, arguments) -> switch (method.getName()) {
            case "getPid" -> pid;
            case "getProperties" -> {
                if (properties == null) {
                    yield null;
                }
                final Hashtable<String, Object> copy = new Hashtable<>(properties);
                copy.put(Constants.SERVICE_PID, pid);
                yield copy;
            }
            default -> throw new UnsupportedOperationException("Configuration." + method.getName() + " is not available without Karaf");
        });
    }

    private static <T> T only(final Class<T> type, final InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(ReadOnlyConfigurationAdmin.class.getClassLoader(), new Class<?>[]{type}, (proxy, method, arguments) ->
                method.getDeclaringClass() != Object.class ? handler.invoke(proxy, method, arguments) : switch (method.getName()) {
                    case "equals" -> proxy == arguments[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> type.getSimpleName() + " without Karaf";
                }));
    }
}
