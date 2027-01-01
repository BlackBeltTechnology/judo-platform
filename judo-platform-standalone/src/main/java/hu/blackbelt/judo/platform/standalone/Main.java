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

import hu.blackbelt.judo.runtime.core.utils.RuntimeVariableResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

/**
 * Starts the application of a directory and runs until SIGTERM. The jars of the application are in {@code app}, the
 * libraries in {@code lib}; both have to be on the class path. {@code etc/judo.properties} and the
 * configurations of the components, {@code etc/<name>.cfg}, are optional.
 * <p>
 * Exit code 1: the application did not start.
 */
public final class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(final String[] arguments) {
        final Path home = Path.of(arguments.length > 0 ? arguments[0] : ".").toAbsolutePath().normalize();
        try {
            final Path settings = home.resolve("etc/judo.properties");
            final StandaloneApplication application = StandaloneApplication.start(
                    RuntimeVariableResolver.builder().propertiesFile(Files.exists(settings) ? settings : null).build(),
                    ComponentConfigurations.read(home.resolve("etc"), System::getenv), Main.class.getClassLoader(), jarsIn(home.resolve("app")));
            Runtime.getRuntime().addShutdownHook(new Thread(application::close, "stop"));
        } catch (Throwable e) {
            // also for errors: threads of libraries would keep a process without an application alive
            try {
                log.error("The application did not start", e);
            } finally {
                Runtime.getRuntime().halt(1);
            }
        }
    }

    /** Compares paths, not text: the same file can be file:/a or file:///a, and a directory or a jar can be a symbolic link. */
    static Predicate<URL> jarsIn(final Path directory) throws IOException {
        final Path real = directory.toRealPath();
        return manifest -> {
            try {
                return manifest.openConnection() instanceof JarURLConnection jar
                        && real.equals(Path.of(jar.getJarFileURL().toURI()).getParent().toRealPath());
            } catch (IOException | URISyntaxException e) {
                throw new IllegalStateException("Could not read " + manifest, e);
            }
        };
    }
}
