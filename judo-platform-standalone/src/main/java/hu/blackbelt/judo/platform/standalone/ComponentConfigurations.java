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

import org.apache.felix.utils.properties.InterpolationHelper;
import org.apache.felix.utils.properties.Properties;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * The configurations of the components. {@code <name>.cfg} has the content of {@code <config name="...">} in the
 * {@code feature.xml} of Karaf. It is read with the library that Karaf uses, so {@code ${env:NAME:-default}} gives the
 * same value: a variable that is not set and has no default is empty.
 */
final class ComponentConfigurations {

    private static final String SUFFIX = ".cfg";
    private static final String ENVIRONMENT = "env:";

    private ComponentConfigurations() {
    }

    /**
     * @param directory   may be missing
     * @param environment value of an environment variable or null
     * @return properties by the name of the configuration
     */
    static Map<String, Map<String, Object>> read(final Path directory, final UnaryOperator<String> environment) {
        final Map<String, Map<String, Object>> configurations = new HashMap<>();
        if (!Files.isDirectory(directory)) {
            return configurations;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, "*" + SUFFIX)) {
            for (Path file : files) {
                final String name = file.getFileName().toString();
                configurations.put(name.substring(0, name.length() - SUFFIX.length()), properties(file, environment));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + directory, e);
        }
        return configurations;
    }

    private static Map<String, Object> properties(final Path file, final UnaryOperator<String> environment) {
        final Map<String, String> values = new LinkedHashMap<>();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            final Properties properties = new Properties(false);
            properties.load(reader);
            properties.forEach(values::put);
            InterpolationHelper.performSubstitution(values, (InterpolationHelper.SubstitutionCallback) name ->
                    name.startsWith(ENVIRONMENT) ? environment.apply(name.substring(ENVIRONMENT.length())) : null);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not read the configuration " + file, e);
        }
        return new HashMap<>(values);
    }
}
