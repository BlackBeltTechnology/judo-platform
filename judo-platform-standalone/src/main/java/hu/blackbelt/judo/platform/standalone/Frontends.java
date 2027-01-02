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

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.jetty.ee10.servlet.ResourceServlet;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.util.URIUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The frontends of the application: jars with static files and the header {@code Web-ContextPath}, as on Karaf. The files
 * are served by the default servlet of Jetty, which Karaf uses too, so the answers have the same headers.
 */
final class Frontends {

    private static final Logger log = LoggerFactory.getLogger(Frontends.class);

    private static final String MANIFEST = "META-INF/MANIFEST.MF";
    private static final String INDEX_PAGE = "frontend-index/index.html";
    /** Directories that describe the jar. */
    private static final Pattern INTERNAL = Pattern.compile("/*(meta-inf|web-inf|osgi-inf|osgi-opt)(/.*)?");

    private final List<Frontend> all;

    /** The JSON of the index page, with the names of Karaf. */
    @JsonPropertyOrder({"bundleSymbolicName", "bundleName", "version", "url", "bundleDescription", "modelName"})
    record Frontend(String bundleSymbolicName, String bundleName, String version, String url, String bundleDescription, String modelName,
                    @JsonIgnore String files) {

        /** Without the slash at the end. Empty for the root. */
        @JsonIgnore
        String path() {
            return url.substring(0, url.length() - 1);
        }
    }

    private Frontends(final List<Frontend> all) {
        this.all = all;
    }

    static Frontends scan(final ClassLoader loader, final Predicate<URL> applicationManifests) throws IOException {
        final List<Frontend> all = new ArrayList<>();
        for (URL url : Collections.list(loader.getResources(MANIFEST))) {
            if (applicationManifests.test(url)) {
                try (InputStream in = url.openStream()) {
                    final Attributes manifest = new Manifest(in).getMainAttributes();
                    if (manifest.getValue("Web-ContextPath") != null) {
                        all.add(frontend(manifest, url));
                    }
                }
            }
        }
        all.sort(Comparator.comparing(Frontend::url));
        all.stream().collect(Collectors.groupingBy(Frontend::path)).values().stream().filter(same -> same.size() > 1).forEach(same -> {
            throw new IllegalStateException("Several frontends have the path " + same.get(0).url() + ": "
                    + same.stream().map(Frontend::bundleSymbolicName).sorted().collect(Collectors.joining(", ")));
        });
        return new Frontends(all);
    }

    private static Frontend frontend(final Attributes manifest, final URL url) {
        final String name = manifest.getValue("Bundle-Name");
        final String path = "/" + manifest.getValue("Web-ContextPath").trim().replaceAll("^/+|/+$", "");
        final String location = url.toString();
        return new Frontend(manifest.getValue("Bundle-SymbolicName"), name, manifest.getValue("Bundle-Version"), path.equals("/") ? path : path + "/",
                manifest.getValue("Bundle-Description"), name == null ? "" : name.split(" - ")[0], location.substring(0, location.length() - MANIFEST.length()));
    }

    /** @param indexRoot path of the page that lists the frontends without the slash at the end, null for none */
    void mount(final ServletContextHandler server, final String indexRoot) {
        for (Frontend frontend : all) {
            if (frontend.path().equals(indexRoot)) {
                throw new IllegalStateException("The frontend " + frontend.bundleSymbolicName() + " has the path of the index page: " + frontend.url());
            }
            mount(server, new Files(frontend.path(), frontend.files()), frontend.path(), frontend.files());
            log.info("Frontend {} on {}", frontend.bundleSymbolicName(), frontend.url());
        }
        if (indexRoot != null) {
            final String page = Frontends.class.getClassLoader().getResource(INDEX_PAGE).toString();
            final String files = page.substring(0, page.lastIndexOf('/') + 1);
            mount(server, new Index(indexRoot, files, all), indexRoot, files);
        }
    }

    private static void mount(final ServletContextHandler server, final Files servlet, final String path, final String files) {
        final ServletHolder holder = new ServletHolder("frontend " + path + "/", servlet);
        holder.setInitParameters(Map.of(
                "baseResource", files,
                "pathInfoOnly", String.valueOf(!path.isEmpty()),
                "dirAllowed", "false",
                "etags", "true",
                // without a cache every request opens the jar
                "maxCacheSize", String.valueOf(64 * 1024 * 1024),
                "maxCachedFileSize", String.valueOf(8 * 1024 * 1024),
                "maxCachedFiles", "4096"));
        server.setWelcomeFiles(new String[]{"index.html"});
        server.addServlet(holder, path.isEmpty() ? "/" : path + "/*");
    }

    private static class Files extends ResourceServlet {

        private final String path;
        private final String files;

        Files(final String path, final String files) {
            this.path = path;
            this.files = files;
        }

        @Override
        protected void doGet(final HttpServletRequest request, final HttpServletResponse response) throws ServletException, IOException {
            if (!path.isEmpty() && request.getPathInfo() == null) {
                // the page has relative links
                redirect(request, response, path + "/" + (request.getQueryString() == null ? "" : "?" + request.getQueryString()));
                return;
            }
            final String file = URIUtil.canonicalPath(URIUtil.decodePath(getEncodedPathInContext(request, false)));
            if (file == null || INTERNAL.matcher(file.toLowerCase(Locale.ROOT)).matches() || file.endsWith("/") && !hasPage(file)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            super.doGet(request, response);
        }

        /** Jetty answers 403 for a directory without a page, Karaf 404. */
        private boolean hasPage(final String directory) {
            try (InputStream page = URI.create(files + URIUtil.encodePath(directory.substring(1)) + "index.html").toURL().openStream()) {
                return true;
            } catch (IOException e) {
                return false;
            }
        }

        /** With the address of the server: Jetty 12 would send only the path. */
        static void redirect(final HttpServletRequest request, final HttpServletResponse response, final String target) throws IOException {
            final String url = request.getRequestURL().toString();
            response.sendRedirect(url.substring(0, url.length() - request.getRequestURI().length()) + target);
        }
    }

    private static final class Index extends Files {

        private final String path;
        private final byte[] list;

        Index(final String path, final String files, final List<Frontend> frontends) {
            super(path, files);
            this.path = path;
            try {
                list = new ObjectMapper().writeValueAsBytes(frontends);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        protected void doGet(final HttpServletRequest request, final HttpServletResponse response) throws ServletException, IOException {
            final String file = path.isEmpty() ? request.getServletPath() : request.getPathInfo();
            if (file == null || file.equals("/")) {
                redirect(request, response, path + "/index.html");
            } else if (file.equals("/application_list.json")) {
                response.setHeader("Cache-Control", "no-cache");
                response.setContentType("application/json;charset=utf-8");
                response.getOutputStream().write(list);
            } else {
                super.doGet(request, response);
            }
        }
    }
}
