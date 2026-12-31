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

import java.io.IOException;
import java.lang.module.ModuleDescriptor.Version;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipFile;

/**
 * Build tool: puts the jars of an application into an unpacked distribution. The class path of the distribution is flat, so
 * a library of the platform is not copied again, whatever version the application wants, and two different classes of
 * the same name stop the build.
 */
public final class ApplicationAssembly {

    private static final Pattern FILE_NAME = Pattern.compile("(.+?)-(\\d[\\w.\\-+]*)\\.jar");

    private final Path libraries;
    private final Path application;
    private final Set<String> accepted;

    /** Different classes of the same name, by the names of the jars that contain them. */
    private final Map<List<String>, List<String>> conflicts = new TreeMap<>(ApplicationAssembly::compare);
    private final List<String> messages = new ArrayList<>();

    private record Jar(Path file, String artifact, String version, Map<String, Long> classes, boolean services) {

        String name() {
            return file.getFileName().toString();
        }
    }

    /**
     * @param home     directory of the distribution
     * @param accepted artifact ids whose classes may differ from the same classes of other jars
     */
    ApplicationAssembly(final Path home, final Set<String> accepted) {
        this.libraries = home.resolve("lib");
        this.application = home.resolve("app");
        this.accepted = accepted;
    }

    /**
     * @param args directory of the distribution, directory of the jars of the application with all their dependencies, then
     *             the artifact ids whose conflicts are accepted (each argument may be a comma separated list)
     */
    public static void main(final String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("Arguments: <distribution> <directory of jars> [<artifact id>,...]");
            System.exit(2);
        }
        final Set<String> accepted = new TreeSet<>();
        for (int i = 2; i < args.length; i++) {
            for (String artifact : args[i].split(",")) {
                accepted.add(artifact.trim());
            }
        }
        final ApplicationAssembly assembly = new ApplicationAssembly(Path.of(args[0]), accepted);
        final boolean successful = assembly.assemble(Path.of(args[1]));
        assembly.messages().forEach(successful ? System.out::println : System.err::println);
        if (!successful) {
            System.exit(1);
        }
    }

    List<String> messages() {
        return messages;
    }

    /** @return false if classes are in conflict, then nothing is copied */
    boolean assemble(final Path directory) throws IOException {
        Files.createDirectories(application);
        if (Files.isSameFile(directory, application)) {
            throw new IOException("The jars of the application must be in another directory: " + directory);
        }
        final Map<String, Jar> platform = new LinkedHashMap<>();
        for (Jar jar : read(libraries)) {
            platform.put(jar.artifact(), jar);
        }
        if (platform.isEmpty()) {
            throw new IOException("Not an unpacked distribution: " + libraries.getParent());
        }
        final Set<String> platformClasses = platform.values().stream().flatMap(jar -> jar.classes().keySet().stream()).collect(Collectors.toSet());

        final List<Jar> own = new ArrayList<>();
        for (Jar jar : read(directory)) {
            final Jar library = platform.get(jar.artifact());
            if (library != null) {
                if (newer(jar.version(), library.version())) {
                    messages.add("The application was built with " + jar.name() + ", it will run with the older " + library.name() + " of the platform");
                }
            } else if (!jar.classes().isEmpty() && !jar.services() && platformClasses.containsAll(jar.classes().keySet())) {
                messages.add(jar.name() + " is left out, libraries of the platform contain all its classes");
            } else {
                own.add(jar);
            }
        }
        findConflicts(platform.values(), own);
        if (!conflicts.isEmpty()) {
            conflicts.forEach((jars, classes) -> messages.add("Different classes with the same name in " + String.join(" and ", jars)
                    + ": " + classes.get(0) + (classes.size() > 1 ? " and " + (classes.size() - 1) + " more" : "")));
            messages.add("Exclude one of the jars, or accept the conflict with the artifact id of one of them. The jar that comes first wins: lib before app, then by name.");
            return false;
        }
        for (Path old : jars(application)) {
            Files.delete(old);
        }
        for (Jar jar : own) {
            Files.copy(jar.file(), application.resolve(jar.name()), StandardCopyOption.REPLACE_EXISTING);
        }
        messages.add("Jars of the application: " + own.size() + ", libraries of the platform: " + platform.size());
        return true;
    }

    private void findConflicts(final Iterable<Jar> platform, final List<Jar> own) {
        final Map<String, List<Jar>> byClass = new HashMap<>();
        for (Jar jar : own) {
            jar.classes().keySet().forEach(name -> byClass.computeIfAbsent(name, key -> new ArrayList<>()).add(jar));
        }
        for (Jar jar : platform) {
            jar.classes().keySet().forEach(name -> byClass.computeIfPresent(name, (key, jars) -> {
                jars.add(0, jar);
                return jars;
            }));
        }
        byClass.forEach((name, jars) -> {
            final List<Jar> checked = jars.stream().filter(jar -> !accepted.contains(jar.artifact())).toList();
            // the libraries of the platform were tested together
            final boolean application = checked.stream().anyMatch(jar -> !jar.file().startsWith(libraries));
            if (application && checked.stream().map(jar -> jar.classes().get(name)).distinct().count() > 1) {
                conflicts.computeIfAbsent(checked.stream().map(Jar::name).sorted().toList(), key -> new ArrayList<>()).add(name);
            }
        });
        conflicts.values().forEach(Collections::sort);
    }

    private static List<Path> jars(final Path directory) throws IOException {
        final List<Path> result = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, "*.jar")) {
            files.forEach(result::add);
        }
        Collections.sort(result);
        return result;
    }

    private static List<Jar> read(final Path directory) throws IOException {
        final List<Jar> result = new ArrayList<>();
        for (Path file : jars(directory)) {
            final Map<String, Long> classes = new HashMap<>();
            boolean services = false;
            // the entries that this version of Java uses of a multi-release jar
            try (JarFile jar = new JarFile(file.toFile(), false, ZipFile.OPEN_READ, Runtime.version())) {
                for (JarEntry entry : jar.versionedStream().toList()) {
                    final String name = entry.getName();
                    services |= name.startsWith("META-INF/services/") && !entry.isDirectory();
                    // the two infos are never loaded by name
                    if (name.endsWith(".class") && !name.startsWith("META-INF/") && !name.endsWith("module-info.class") && !name.endsWith("package-info.class")) {
                        classes.put(name.substring(0, name.length() - ".class".length()).replace('/', '.'), entry.getCrc());
                    }
                }
            }
            final Matcher matcher = FILE_NAME.matcher(file.getFileName().toString());
            final boolean versioned = matcher.matches();
            result.add(new Jar(file, versioned ? matcher.group(1) : file.getFileName().toString().replaceAll("\\.jar$", ""),
                    versioned ? matcher.group(2) : "", classes, services));
        }
        return result;
    }

    private static boolean newer(final String version, final String other) {
        try {
            return Version.parse(version).compareTo(Version.parse(other)) > 0;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static int compare(final List<String> left, final List<String> right) {
        return left.toString().compareTo(right.toString());
    }
}
