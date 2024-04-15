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

import java.util.*;
import java.util.stream.Collectors;

public interface TrackerBasedComponentConfigurator<T> {

    Collection<String> getPIDs(T instance);


    default Map<String, Object> getPidProperties(Map<String, Object> props, Map<String, Collection<String>> allPids, String pid) {
        final Map<String, Object> result = props != null ? props.entrySet().stream()
                .filter(e -> allPids.get(pid).contains(e.getKey()))
                .collect(Collectors.toMap(e -> e.getKey(), e -> e.getValue()))
                : new HashMap<>();

        return result;

    }


    default Map<String, Object> getAdditionalProperties(String pid, String name, T instance,  Dictionary<String, Object> properties) {
        return Collections.emptyMap();
    }

    default String getTargetNamePropertyKey(final String pid) {
        return TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY;
    }

    default void registerCustomServices(String name, T instance) {
    }

    default void unregisterCustomServices(String name) {
    }
}
