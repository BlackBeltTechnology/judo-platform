package hu.blackbelt.judo.services.model.bundle.deployer.traces;

/*-
 * #%L
 * JUDO Services Model Bundle Deployer
 * %%
 * Copyright (C) 2018 - 2026 BlackBelt Technology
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

import hu.blackbelt.judo.tatami.core.TraceEntry;
import hu.blackbelt.judo.tatami.core.TraceLoadException;
import hu.blackbelt.judo.tatami.core.ZetaTraceLoader;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.ResourceSet;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads trace files written by either engine. Tatami writes ETL traces as XMI and Zeta traces as JSON
 * ({@code TransformationTrace.saveToJson}); model bundles may contain either.
 * See change: split-etl-artifacts.
 */
public final class ZetaJsonTraceSupport {

    private static final int PEEK_LIMIT = 4096;

    private ZetaJsonTraceSupport() {
    }

    /** Wraps the stream so {@link #isJson(BufferedInputStream)} can peek without consuming it. */
    public static BufferedInputStream markable(InputStream inputStream) {
        return inputStream instanceof BufferedInputStream
                ? (BufferedInputStream) inputStream
                : new BufferedInputStream(inputStream);
    }

    /** True when the first non-blank character (after an optional UTF-8 BOM) is '{'. The stream is reset. */
    public static boolean isJson(BufferedInputStream inputStream) throws IOException {
        inputStream.mark(PEEK_LIMIT);
        try {
            for (int i = 0; i < PEEK_LIMIT; i++) {
                int c = inputStream.read();
                if (c < 0) {
                    return false;
                }
                if (c == 0xEF || c == 0xBB || c == 0xBF || Character.isWhitespace(c)) {
                    continue;
                }
                return c == '{';
            }
            return false;
        } finally {
            inputStream.reset();
        }
    }

    /**
     * Loads a Zeta JSON trace into the legacy source to targets map, resolving elements in the given resource sets.
     * Each target appears once per source (EObject identity), matching the tatami-side conversion.
     */
    public static Map<EObject, List<EObject>> load(InputStream inputStream, ResourceSet... resourceSets)
            throws IOException {
        List<TraceEntry> entries;
        try {
            entries = new ZetaTraceLoader().loadTrace(inputStream, Arrays.asList(resourceSets));
        } catch (TraceLoadException e) {
            throw new IOException("Unable to load Zeta JSON trace: " + e.getMessage(), e);
        }
        Map<EObject, List<EObject>> trace = new LinkedHashMap<>();
        for (TraceEntry entry : entries) {
            for (EObject source : entry.getSources()) {
                List<EObject> targets = trace.computeIfAbsent(source, k -> new ArrayList<>());
                for (EObject target : entry.getTargets()) {
                    if (targets.stream().noneMatch(t -> t == target)) {
                        targets.add(target);
                    }
                }
            }
        }
        return trace;
    }
}
