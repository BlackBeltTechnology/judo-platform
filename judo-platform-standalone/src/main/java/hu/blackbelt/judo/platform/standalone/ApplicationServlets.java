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

import jakarta.servlet.Servlet;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.ops4j.pax.web.service.http.HttpContext;
import org.ops4j.pax.web.service.http.HttpService;
import org.ops4j.pax.web.service.http.NamespaceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Dictionary;
import java.util.Map;
import java.util.TreeMap;

/** The servlets that the components of the application register. They answer as soon as the port is open. */
final class ApplicationServlets implements HttpService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationServlets.class);

    private final Map<String, ServletHolder> servlets = new TreeMap<>();
    private ServletContextHandler server;

    @Override
    public synchronized void registerServlet(final String alias, final Servlet servlet, final Dictionary<?, ?> parameters, final HttpContext context) throws NamespaceException {
        if (context != null) {
            throw unavailable("an HttpContext");
        }
        if (alias == null || !alias.equals("/") && (!alias.startsWith("/") || alias.endsWith("/"))) {
            throw new IllegalArgumentException("Invalid path of a servlet: " + alias);
        }
        if (servlets.containsKey(alias)) {
            throw new NamespaceException("Several servlets have the path " + alias);
        }
        final ServletHolder holder = new ServletHolder("application " + alias, servlet);
        // at the start, so an error of its init() stops the application
        holder.setInitOrder(1);
        if (parameters != null) {
            Collections.list(parameters.keys()).forEach(name -> holder.setInitParameter(name.toString(), parameters.get(name).toString()));
        }
        servlets.put(alias, holder);
        if (server != null) {
            mount(alias, holder);
        }
    }

    /** For the stop: the components stop after the web server, so the servlet does not answer any more. */
    @Override
    public synchronized void unregister(final String alias) {
        if (!servlets.containsKey(alias)) {
            throw new IllegalArgumentException("No servlet has the path " + alias);
        }
        if (server != null && server.isStarted()) {
            throw unavailable("unregister while the application runs");
        }
        servlets.remove(alias);
    }

    @Override
    public void registerResources(final String alias, final String name, final HttpContext context) {
        throw unavailable("registerResources");
    }

    @Override
    public HttpContext createDefaultHttpContext() {
        throw unavailable("an HttpContext");
    }

    synchronized void mount(final ServletContextHandler handler) {
        server = handler;
        servlets.forEach(this::mount);
    }

    private void mount(final String alias, final ServletHolder holder) {
        server.addServlet(holder, alias.equals("/") ? alias : alias + "/*");
        log.info("Servlet {} on {}", holder.getClassName(), alias);
    }

    private static UnsupportedOperationException unavailable(final String what) {
        return new UnsupportedOperationException("HttpService without Karaf: " + what + " is not available");
    }
}
