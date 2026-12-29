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

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MainTest {

    @TempDir
    private Path home;

    @Test
    void selectsTheJarsOfTheApplicationAlsoThroughALink() throws Exception {
        final Path app = Files.createDirectories(home.resolve("real/with space/app"));
        final Path link = Files.createSymbolicLink(home.resolve("link"), home.resolve("real/with space"));
        final URL application = jar(app.resolve("a.jar"));
        final URL linked = Files.createSymbolicLink(app.resolve("b.jar"), Path.of(jar(Files.createDirectories(home.resolve("shared")).resolve("s.jar")).toURI())).toUri().toURL();
        final URL library = jar(Files.createDirectories(home.resolve("real/with space/lib")).resolve("l.jar"));
        try (URLClassLoader loader = new URLClassLoader(new URL[]{application, linked, library}, null)) {
            final List<URL> all = Collections.list(loader.findResources("META-INF/MANIFEST.MF"));
            assertEquals(3, all.size());
            for (Path directory : List.of(app, link.resolve("app"))) {
                final List<URL> selected = all.stream().filter(Main.jarsIn(directory)).toList();
                assertEquals(2, selected.size());
                assertEquals(true, selected.stream().noneMatch(manifest -> manifest.toString().contains("l.jar")));
            }
        }
    }

    private static URL jar(final Path file) throws IOException {
        final Manifest manifest = new Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        new JarOutputStream(Files.newOutputStream(file), manifest).close();
        return file.toUri().toURL();
    }
}
