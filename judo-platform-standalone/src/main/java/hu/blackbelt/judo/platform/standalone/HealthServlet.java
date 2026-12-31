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

import com.fasterxml.jackson.databind.ObjectMapper;
import hu.blackbelt.judo.platform.standalone.HealthCheck.Result;
import hu.blackbelt.judo.platform.standalone.HealthCheck.Status;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@code /system/health} as on Karaf: {@code /system/health?tags=<model>&format=json}, {@code /system/health.json} or
 * {@code /system/health/<model>.json}. Tags that do not contain the model select nothing, which is OK on Karaf too.
 * Other parameters of Karaf are ignored.
 */
final class HealthServlet extends HttpServlet {

    static final String PATH = "/system/health";
    private static final List<String> FORMATS = List.of("html", "json", "txt");
    private static final DateTimeFormatter FINISHED = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS");

    private final transient HealthCheck health;
    private final String modelName;

    HealthServlet(final HealthCheck health, final String modelName) {
        this.health = health;
        this.modelName = modelName;
    }

    void mount(final ServletContextHandler server) {
        final ServletHolder holder = new ServletHolder("health", this);
        server.addServlet(holder, PATH + "/*");
        FORMATS.forEach(format -> server.addServlet(holder, PATH + "." + format));
    }

    @Override
    protected void doGet(final HttpServletRequest request, final HttpServletResponse response) throws IOException {
        // empty, /tag, /tag.json or .json
        String path = (request.getServletPath() + (request.getPathInfo() == null ? "" : request.getPathInfo())).substring(PATH.length());
        String format = request.getParameter("format") == null || request.getParameter("format").isBlank() ? "html" : request.getParameter("format");
        for (String extension : FORMATS) {
            if (path.endsWith("." + extension)) {
                format = extension;
                path = path.substring(0, path.length() - extension.length() - 1);
            }
        }
        final String tags = path.length() > 1 ? path.substring(1) : request.getParameter("tags");
        final List<Result> results = selected(tags) ? health.results() : List.of();
        final Status overall = HealthCheck.overall(results);

        response.setStatus(overall.compareTo(Status.WARN) <= 0 ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("X-Health", overall.name());
        switch (format) {
            case "html" -> {
                response.setContentType("text/html;charset=utf-8");
                response.getWriter().write(html(overall, results));
            }
            case "json" -> {
                response.setContentType("application/json;charset=utf-8");
                response.getWriter().write(json(overall, results));
            }
            case "txt" -> {
                response.setContentType("text/plain;charset=utf-8");
                response.getWriter().write(overall.name());
            }
            default -> {
                response.setContentType("text/plain;charset=utf-8");
                response.getWriter().println("Invalid format " + format + " - supported formats: " + FORMATS);
            }
        }
    }

    /** {@code -tag} excludes. */
    private boolean selected(final String tags) {
        final List<String> all = tags == null ? List.of() : Arrays.stream(tags.split("[,;]+")).map(String::trim).filter(tag -> !tag.isEmpty()).toList();
        return !all.contains("-" + modelName) && (all.contains(modelName) || all.stream().allMatch(tag -> tag.startsWith("-")));
    }

    private String json(final Status overall, final List<Result> results) throws IOException {
        final Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("overallResult", overall.name());
        answer.put("results", results.stream().map(result -> {
            final Map<String, Object> check = new LinkedHashMap<>();
            check.put("name", result.name());
            check.put("status", result.status().name());
            check.put("timeInMs", result.milliseconds());
            check.put("finishedAt", FINISHED.format(result.finished()));
            check.put("tags", List.of(modelName));
            final Map<String, String> message = new LinkedHashMap<>();
            message.put("status", result.status().name());
            message.put("message", result.message());
            check.put("messages", List.of(message));
            return check;
        }).toList());
        return new ObjectMapper().writeValueAsString(answer);
    }

    private String html(final Status overall, final List<Result> results) {
        return "<html><head><title>System Health</title><style>body{font:12px sans-serif} td,th{padding:5px;text-align:left} .OK{background:#cfc}"
                + " .WARN{background:#ffe569} .TEMPORARILY_UNAVAILABLE{background:#dab6fc} .CRITICAL{background:#f0975a}</style></head><body>"
                + "<h1>System Health</h1><p><strong class='" + overall + "'>Overall Result: " + overall + "</strong></p>"
                + "<table><tr><th>Health Check</th><th>Status</th><th>Log</th><th>Finished At</th><th>Time</th></tr>"
                + results.stream().map(result -> "<tr class='" + result.status() + "'><td>" + result.name() + "</td><td>" + result.status() + "</td><td>"
                        + escape(result.message()) + "</td><td>" + FINISHED.format(result.finished()) + "</td><td>" + result.milliseconds() + "ms</td></tr>")
                        .collect(Collectors.joining())
                + "</table></body></html>";
    }

    private static String escape(final String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
