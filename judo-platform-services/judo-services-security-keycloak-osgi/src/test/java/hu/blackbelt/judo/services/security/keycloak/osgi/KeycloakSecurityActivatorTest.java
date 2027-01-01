package hu.blackbelt.judo.services.security.keycloak.osgi;

/*-
 * #%L
 * JUDO Services Keycloak Security (for OSGi runtime)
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

import hu.blackbelt.judo.services.security.keycloak.osgi.component.KeycloakUserManagerComponent;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Hashtable;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * JNG-6506: the setting userManagerEnabled has to reach the user manager.
 */
class KeycloakSecurityActivatorTest {

    private static final Path TEMPLATE = Path.of("../../judo-platform-config-templates/src/main/resources/judo-platform-config-templates",
            KeycloakSecurityActivator.class.getName() + ".template");

    @Test
    void userManagerSwitchedOff() {
        assertEquals("false", enabled(Map.of("enableUserManager", "false")));
    }

    @Test
    void userManagerSwitchedOn() {
        assertEquals("true", enabled(Map.of("enableUserManager", "true")));
    }

    @Test
    void enabledByDefault() {
        assertEquals("true", enabled(Map.of()));
    }

    @Test
    void sameNameInTemplate() throws Exception {
        assertTrue(Files.readAllLines(TEMPLATE).contains(KeycloakSecurityActivator.ENABLE_USER_MANAGER + "=${userManagerEnabled!\"true\"}"));
    }

    private static String enabled(final Map<String, Object> properties) {
        final KeycloakSecurityActivator activator = new KeycloakSecurityActivator();
        activator.start(properties, mock(KeycloakSecurityActivator.Config.class));
        return String.valueOf(activator.getAdditionalProperties(KeycloakUserManagerComponent.class.getName(), "test", null, new Hashtable<>()).get("enabled"));
    }
}
