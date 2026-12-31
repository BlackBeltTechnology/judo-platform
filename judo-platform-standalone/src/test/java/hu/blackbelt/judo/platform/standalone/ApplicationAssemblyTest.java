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
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationAssemblyTest {

    @TempDir
    private Path directory;

    private Path home;
    private Path jars;

    @BeforeEach
    void distribution() throws IOException {
        home = Files.createDirectories(directory.resolve("home"));
        jars = Files.createDirectories(directory.resolve("jars"));
        jar(home.resolve("lib/guava-33.4.8-jre.jar"), "com/google/Lists.class=33");
        jar(home.resolve("lib/transaction-api-1.2.jar"), "javax/transaction/Status.class=a", "javax/transaction/Scoped.class=a");
        Files.createDirectories(home.resolve("app"));
        Files.createFile(home.resolve("app/README.txt"));
    }

    /** @param entries name=content */
    private static void jar(final Path file, final String... entries) throws IOException {
        Files.createDirectories(file.getParent());
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            for (String entry : entries) {
                zip.putNextEntry(new ZipEntry(entry.split("=")[0]));
                zip.write(entry.split("=", 2)[1].getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
    }

    private List<String> application() throws IOException {
        try (Stream<Path> files = Files.list(home.resolve("app"))) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    private ApplicationAssembly assembly(final String... accepted) {
        return new ApplicationAssembly(home, Set.of(accepted));
    }

    @Test
    void onlyOwnJarsAreCopied() throws IOException {
        jar(jars.resolve("shop-app-1.0.0.20261230_1_a_develop.jar"), "shop/Order.class=1");
        jar(jars.resolve("guava-30.0-jre.jar"), "com/google/Lists.class=30");

        final ApplicationAssembly assembly = assembly();
        assertTrue(assembly.assemble(jars));

        assertEquals(List.of("README.txt", "shop-app-1.0.0.20261230_1_a_develop.jar"), application());
        assertEquals(List.of("Jars of the application: 1, libraries of the platform: 2"), assembly.messages());
    }

    @Test
    void newerLibraryOfTheApplicationIsReported() throws IOException {
        jar(jars.resolve("guava-33.10.0-jre.jar"), "com/google/Lists.class=34");

        final ApplicationAssembly assembly = assembly();
        assertTrue(assembly.assemble(jars));

        assertEquals("The application was built with guava-33.10.0-jre.jar, it will run with the older guava-33.4.8-jre.jar of the platform", assembly.messages().get(0));
        assertEquals(List.of("README.txt"), application());
    }

    @Test
    void sameLibraryWithAnotherNameIsLeftOut() throws IOException {
        jar(jars.resolve("geronimo-jta-1.1.jar"), "javax/transaction/Status.class=b");

        final ApplicationAssembly assembly = assembly();
        assertTrue(assembly.assemble(jars));

        assertEquals("geronimo-jta-1.1.jar is left out, libraries of the platform contain all its classes", assembly.messages().get(0));
        assertEquals(List.of("README.txt"), application());
    }

    @Test
    void jarsWithoutClassesAreCopied() throws IOException {
        jar(jars.resolve("shop-frontend-1.0.jar"), "web/index.html=x");

        assertTrue(assembly().assemble(jars));
        assertEquals(List.of("README.txt", "shop-frontend-1.0.jar"), application());
    }

    @Test
    void differentClassesOfTheSameNameStopTheBuild() throws IOException {
        Files.createFile(home.resolve("app/old-1.0.jar"));
        jar(jars.resolve("itext-2.1.7.jar"), "com/lowagie/Document.class=1", "com/lowagie/Font.class=1", "com/lowagie/Same.class=1", "com/lowagie/Old.class=1");
        jar(jars.resolve("openpdf-1.3.jar"), "com/lowagie/Document.class=2", "com/lowagie/Font.class=2", "com/lowagie/Same.class=1");

        final ApplicationAssembly assembly = assembly();
        assertFalse(assembly.assemble(jars));

        assertEquals("Different classes with the same name in itext-2.1.7.jar and openpdf-1.3.jar: com.lowagie.Document and 1 more", assembly.messages().get(0));
        assertEquals(2, assembly.messages().size());
        assertEquals(List.of("README.txt", "old-1.0.jar"), application());
    }

    @Test
    void conflictWithThePlatformStopsTheBuildTooIfTheJarHasOtherClasses() throws IOException {
        jar(jars.resolve("bundle-1.0.jar"), "javax/transaction/Status.class=b", "shop/Order.class=1");

        assertFalse(assembly().assemble(jars));
        assertTrue(assembly("transaction-api").assemble(jars));
        assertTrue(assembly("bundle").assemble(jars));
        assertEquals(List.of("README.txt", "bundle-1.0.jar"), application());
    }

    @Test
    void identicalClassesAndInfosAreNoConflict() throws IOException {
        jar(jars.resolve("a-1.0.jar"), "x/Same.class=1", "module-info.class=a", "x/package-info.class=a", "META-INF/versions/11/x/Same.class=a");
        jar(jars.resolve("b-1.0.jar"), "x/Same.class=1", "module-info.class=b", "x/package-info.class=b", "META-INF/versions/11/x/Same.class=b");

        assertTrue(assembly().assemble(jars));
    }

    @Test
    void classesForTheRunningJavaAreCompared() throws IOException {
        final String release = "META-INF/MANIFEST.MF=Manifest-Version: 1.0\nMulti-Release: true\n";
        jar(jars.resolve("a-1.0.jar"), release, "x/Same.class=1", "META-INF/versions/11/x/Same.class=a", "META-INF/versions/99/x/Same.class=c");
        jar(jars.resolve("b-1.0.jar"), release, "x/Same.class=2", "META-INF/versions/11/x/Same.class=a", "META-INF/versions/99/x/Same.class=d");
        assertTrue(assembly().assemble(jars));

        jar(jars.resolve("c-1.0.jar"), release, "x/Same.class=1", "META-INF/versions/11/x/Same.class=b");
        assertFalse(assembly().assemble(jars));
    }

    @Test
    void acceptedJarDoesNotHideAnotherConflict() throws IOException {
        jar(jars.resolve("a-1.0.jar"), "x/Same.class=1");
        jar(jars.resolve("b-1.0.jar"), "x/Same.class=1");
        jar(jars.resolve("c-1.0.jar"), "x/Same.class=2");

        final ApplicationAssembly assembly = assembly("a");
        assertFalse(assembly.assemble(jars));
        assertTrue(assembly.messages().get(0).startsWith("Different classes with the same name in b-1.0.jar and c-1.0.jar:"));
        assertTrue(assembly("a", "b").assemble(jars));
        assertTrue(assembly("c").assemble(jars));
    }

    @Test
    void conflictInsideThePlatformIsNotReported() throws IOException {
        jar(home.resolve("lib/commons-logging-1.2.jar"), "logging/Log.class=1");
        jar(home.resolve("lib/spring-jcl-6.2.7.jar"), "logging/Log.class=2");
        jar(jars.resolve("jcl-over-slf4j-1.7.jar"), "logging/Log.class=3", "logging/Own.class=3");

        assertFalse(assembly().assemble(jars));
        assertTrue(assembly("jcl-over-slf4j").assemble(jars));
    }

    @Test
    void directoryOfTheDistributionIsRefusedAsSource() throws IOException {
        jar(home.resolve("app/shop-1.0.jar"), "shop/Order.class=1");
        final Path link = Files.createSymbolicLink(directory.resolve("link"), home.resolve("app"));

        assertThrows(IOException.class, () -> assembly().assemble(home.resolve("app")));
        assertThrows(IOException.class, () -> assembly().assemble(link));
        assertEquals(List.of("README.txt", "shop-1.0.jar"), application());
    }

    @Test
    void jarsOfAnEarlierBuildAreRemoved() throws IOException {
        jar(jars.resolve("shop-app-1.0.0.jar"), "shop/Order.class=1");
        assertTrue(assembly().assemble(jars));
        Files.move(jars.resolve("shop-app-1.0.0.jar"), jars.resolve("shop-app-1.0.1.jar"));
        assertTrue(assembly().assemble(jars));

        assertEquals(List.of("README.txt", "shop-app-1.0.1.jar"), application());
    }

    @Test
    void directoryWithoutLibrariesIsRefused() throws IOException {
        Files.createDirectories(directory.resolve("other/lib"));

        assertThrows(IOException.class, () -> new ApplicationAssembly(directory.resolve("other"), Set.of()).assemble(jars));
    }
}
