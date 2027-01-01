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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs {@code bin/judo} with a "java" that prints its arguments. */
@DisabledOnOs(OS.WINDOWS)
class StartScriptTest {

    @TempDir
    private Path directory;

    private Path home;

    @BeforeEach
    void distribution() throws IOException {
        home = Files.createDirectories(directory.toRealPath().resolve("my application"));
        for (String jar : new String[]{"lib/b.jar", "lib/B.jar2", "lib/a-2.jar", "app/a-1.jar", "app/shop.jar", "app/README.txt"}) {
            Files.createDirectories(home.resolve(jar).getParent());
            Files.createFile(home.resolve(jar));
        }
        executable(home.resolve("bin/judo"), Files.readString(Path.of("src/main/distribution/bin/judo")));
        executable(directory.resolve("java/bin/java"), "#!/bin/sh\nprintf '%s\\n' \"locale $LC_ALL\" \"$@\"\nexit 3\n");
    }

    private static void executable(final Path file, final String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        assertTrue(file.toFile().setExecutable(true));
    }

    private List<String> run(final Path script, final int exitCode, final Map<String, String> environment) throws Exception {
        final ProcessBuilder builder = new ProcessBuilder(script.toString()).redirectErrorStream(true).directory(directory.toFile());
        final String path = builder.environment().get("PATH");
        builder.environment().clear();
        builder.environment().putAll(Map.of("PATH", path, "JAVA_HOME", directory.resolve("java").toString()));
        builder.environment().putAll(environment);
        final Process process = builder.start();
        final List<String> output = new String(process.getInputStream().readAllBytes()).lines().toList();
        assertEquals(exitCode, process.waitFor(), output.toString());
        return output;
    }

    @Test
    void librariesOfThePlatformComeFirstInAFixedOrder() throws Exception {
        assertEquals(List.of("locale C.UTF-8", "-XX:MaxRAMPercentage=70", "-XX:+ExitOnOutOfMemoryError", "-Dlogback.configurationFile=" + home + "/etc/logback.xml",
                // as on Karaf, for libraries that use reflection
                "--add-opens=java.base/java.lang=ALL-UNNAMED", "--add-opens=java.base/java.net=ALL-UNNAMED",
                "--add-opens=java.base/java.security=ALL-UNNAMED", "--add-opens=java.base/java.util=ALL-UNNAMED",
                "-cp", home + "/lib/a-2.jar:" + home + "/lib/b.jar:" + home + "/app/a-1.jar:" + home + "/app/shop.jar",
                "hu.blackbelt.judo.platform.standalone.Main", home.toString()), run(home.resolve("bin/judo"), 3, Map.of()));
    }

    @Test
    void ownOptionsComeAfterTheDefaults() throws Exception {
        final List<String> output = run(home.resolve("bin/judo"), 3, Map.of("LANG", "hu_HU.UTF-8", "JAVA_OPTS", "-Xmx1g -Da=b", "EXTRA_JAVA_OPTS", "-Dc=d"));

        assertEquals("locale ", output.get(0));
        assertEquals(List.of("-Xmx1g", "-Da=b", "-Dc=d", "-cp"), output.subList(8, 12));
    }

    @Test
    void worksThroughSymbolicLinks() throws Exception {
        Files.createSymbolicLink(home.resolve("bin/relative"), Path.of("judo"));
        final Path link = Files.createSymbolicLink(directory.resolve("link"), home.resolve("bin/relative"));

        final List<String> output = run(link, 3, Map.of());
        assertEquals(home.toString(), output.get(output.size() - 1));
    }

    @Test
    void missingJavaIsNamed() throws Exception {
        assertEquals(List.of("Java was not found: /nowhere/bin/java"), run(home.resolve("bin/judo"), 1, Map.of("JAVA_HOME", "/nowhere")));
    }
}
