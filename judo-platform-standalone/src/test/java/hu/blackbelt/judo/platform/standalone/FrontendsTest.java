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

import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.OutputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The expected answers are those of a generated frontend on Karaf. */
class FrontendsTest {

    @TempDir
    Path directory;

    private final Server server = new Server(0);
    private final ServletContextHandler context = new ServletContextHandler(ServletContextHandler.SESSIONS);
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void setHandler() {
        server.setHandler(context);
    }

    @AfterEach
    void stop() throws Exception {
        server.stop();
    }

    private URL frontend(final String name, final String path) throws Exception {
        final Path jar = directory.resolve(name + ".jar");
        final Manifest manifest = new Manifest();
        Map.of("Manifest-Version", "1.0", "Bundle-SymbolicName", "test." + name, "Bundle-Name", "shop - " + name + " frontend", "Bundle-Version", "1.2.3")
                .forEach(manifest.getMainAttributes()::putValue);
        if (path != null) {
            manifest.getMainAttributes().putValue("Web-ContextPath", path);
        }
        try (OutputStream file = Files.newOutputStream(jar); JarOutputStream out = new JarOutputStream(file, manifest)) {
            for (String entry : new String[]{"index.html", "assets/", "assets/main.js", "META-INF/secret.txt", "WEB-INF/web.xml"}) {
                out.putNextEntry(new ZipEntry(entry));
                if (!entry.endsWith("/")) {
                    out.write((name + " " + entry).getBytes());
                }
            }
        }
        return jar.toUri().toURL();
    }

    private void start(final String indexRoot, final URL... jars) throws Exception {
        Frontends.scan(new URLClassLoader(jars, null), manifest -> true).mount(context, indexRoot);
        server.start();
    }

    private HttpResponse<String> get(final String path, final String... headers) throws Exception {
        final HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + ((ServerConnector) server.getConnectors()[0]).getLocalPort() + path));
        if (headers.length > 0) {
            request.headers(headers);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void eachFrontendHasItsPath() throws Exception {
        start("/apps", frontend("customer", "/"), frontend("admin", "/shop_react/admin"), frontend("noFrontend", null));

        assertEquals("customer index.html", get("/").body());
        assertEquals("customer assets/main.js", get("/assets/main.js").body());
        assertEquals("admin index.html", get("/shop_react/admin/").body());
        assertEquals("admin assets/main.js", get("/shop_react/admin/assets/main.js").body());

        final HttpResponse<String> withoutSlash = get("/shop_react/admin?a=b");
        assertEquals(302, withoutSlash.statusCode());
        assertTrue(withoutSlash.headers().firstValue("Location").orElseThrow().endsWith("/shop_react/admin/?a=b"), withoutSlash.headers().toString());
        assertEquals(404, get("/shop_react/other").statusCode());
    }

    @Test
    void browserCanKeepTheFiles() throws Exception {
        start(null, frontend("customer", "/"));

        final HttpResponse<String> first = get("/assets/main.js");
        assertEquals("text/javascript", first.headers().firstValue("Content-Type").orElseThrow().replace("application", "text"));
        assertEquals(304, get("/assets/main.js", "If-None-Match", first.headers().firstValue("ETag").orElseThrow()).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/META-INF/secret.txt", "/meta-inf/secret.txt", "/%4dETA-INF/secret.txt", "/assets/../META-INF/secret.txt", "/assets/%2e%2e/META-INF/secret.txt",
            "//META-INF/secret.txt", "/WEB-INF/web.xml", "/META-INF/MANIFEST.MF"})
    void internalFilesAreNotServed(final String path) throws Exception {
        start(null, frontend("customer", "/"), frontend("admin", "/admin"));

        assertTrue(get(path).statusCode() >= 400, path + ": " + get(path).body());
        assertTrue(get("/admin" + path).statusCode() >= 400, "/admin" + path + ": " + get("/admin" + path).body());
    }

    @Test
    void indexPageListsTheFrontends() throws Exception {
        start("/apps", frontend("admin", "/shop_react/admin"));

        for (String path : new String[]{"/apps", "/apps/"}) {
            assertTrue(get(path).headers().firstValue("Location").orElseThrow().endsWith("/apps/index.html"));
        }
        assertTrue(get("/apps/index.html").body().contains("application_list.json"));
        assertEquals(200, get("/apps/bootstrap.min.css").statusCode());
        assertEquals("[{\"bundleSymbolicName\":\"test.admin\",\"bundleName\":\"shop - admin frontend\",\"version\":\"1.2.3\",\"url\":\"/shop_react/admin/\","
                + "\"bundleDescription\":null,\"modelName\":\"shop\"}]", get("/apps/application_list.json").body());
    }

    @Test
    void indexPageOnTheRoot() throws Exception {
        start("", frontend("admin", "/shop_react/admin"));

        assertTrue(get("/").headers().firstValue("Location").orElseThrow().matches("http://localhost:\\d+/index.html"), get("/").headers().toString());
        assertTrue(get("/index.html").body().contains("application_list.json"));
        assertTrue(get("/application_list.json").body().contains("test.admin"));
        assertEquals("admin index.html", get("/shop_react/admin/").body());
    }

    @Test
    void samePathTwiceIsAnError() throws Exception {
        final URL[] jars = {frontend("a", "/shop"), frontend("b", "/shop/")};
        assertEquals("Several frontends have the path /shop/: test.a, test.b", assertThrows(IllegalStateException.class, () -> start("/apps", jars)).getMessage());
        final URL root = frontend("d", "/");
        assertEquals("The frontend test.d has the path of the index page: /", assertThrows(IllegalStateException.class, () -> start("", root)).getMessage());
        final URL apps = frontend("c", "/apps");
        assertEquals("The frontend test.c has the path of the index page: /apps/", assertThrows(IllegalStateException.class, () -> start("/apps", apps)).getMessage());
    }
}
