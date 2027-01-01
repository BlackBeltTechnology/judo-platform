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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentConfigurationsTest {

    @TempDir
    private Path etc;

    /** Blocks of the feature.xml files of RackInspect and ParkHere, with their indentation. */
    @Test
    void readsWhatIsInTheFeatureFile() throws Exception {
        write("aiProcessingConfig.cfg", """

                    # every 5 minutes
                    endpoint = ${env:AI_ENDPOINT:-}
                    statusUrl = ${env:AI_STATUS:-http://localhost/a?b=c}
                    timeout = ${env:AI_TIMEOUT:-10}
                    admins=${env:ADMINS}
                    name = Ödön
                    both = ${name} ${timeout}
                    scheduler.expression=0 0/5 * * * ?
                    scheduler.concurrent=false
                """);
        write("placeholder.cfg", "    // Placeholder\n");
        write("judo.properties", "a=b");

        final Map<String, Map<String, Object>> configurations = ComponentConfigurations.read(etc, Map.of("AI_TIMEOUT", "20")::get);

        assertEquals(Map.of("endpoint", "", "statusUrl", "http://localhost/a?b=c", "timeout", "20", "admins", "", "name", "Ödön", "both", "Ödön 20",
                "scheduler.expression", "0 0/5 * * * ?", "scheduler.concurrent", "false"), configurations.get("aiProcessingConfig"));
        assertTrue(configurations.containsKey("placeholder"));
        assertEquals(2, configurations.size());
    }

    @Test
    void directoryIsOptional() {
        assertEquals(Map.of(), ComponentConfigurations.read(etc.resolve("missing"), name -> null));
    }

    @Test
    void namesTheFileWithAnError() throws Exception {
        write("loop.cfg", "a=${b}\nb=${a}\n");
        final IllegalStateException e = assertThrows(IllegalStateException.class, () -> ComponentConfigurations.read(etc, name -> null));
        assertEquals("Could not read the configuration " + etc.resolve("loop.cfg"), e.getMessage());
    }

    private void write(final String name, final String content) throws Exception {
        Files.writeString(etc.resolve(name), content, StandardCharsets.UTF_8);
    }
}
