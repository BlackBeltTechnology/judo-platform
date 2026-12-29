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
import java.io.InputStream;
import java.net.URL;
import java.util.List;
import java.util.jar.Manifest;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/** The header {@code Judo-Models: name=northwind;version=1.0.0} of a jar with a model. */
final class ModelHeader {

    private static final Pattern NAME = Pattern.compile("(?:^|[,;])\\s*name=([^;,\\s]+)");

    private ModelHeader() {
    }

    static List<String> read(final URL manifest) throws IOException {
        try (InputStream stream = manifest.openStream()) {
            final String header = new Manifest(stream).getMainAttributes().getValue("Judo-Models");
            return header == null ? List.of() : NAME.matcher(header).results().map((MatchResult result) -> result.group(1)).toList();
        }
    }
}
