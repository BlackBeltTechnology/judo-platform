package hu.blackbelt.judo.services.healthcheck.osgi.servlet;

/*-
 * #%L
 * JUDO Services Healthcheck (for OSGi runtime)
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

import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.osgi.service.metatype.annotations.Option;

@ObjectClassDefinition(name = "Apache Felix Health Check Executor Servlet", description = "Serializes health check results into html, json or txt format")
@interface HealthCheckExecutorServletConfiguration {

    String SERVLET_PATH_DEFAULT = "/system/health";

    @AttributeDefinition(name = "Path", description = "Servlet path (defaults to " + SERVLET_PATH_DEFAULT
            + " in order to not be accessible via Apache/Internet)")
    String servletPath() default SERVLET_PATH_DEFAULT;

    @AttributeDefinition(name = "Http Status Mapping", description = "Maps HC result status values to http response codes. Can be overwritten via request parameter 'httpStatus'")
    String httpStatusMapping() default "OK:200,WARN:200,CRITICAL:503,TEMPORARILY_UNAVAILABLE:503,HEALTH_CHECK_ERROR:500";

    @AttributeDefinition(name = "Timeout", description = "Timeout for health check executor. If not configured (left to -1), the default from health check executor's configuration is taken. The setting can always be overwritten by request parameter 'timeout'")
    long timeout() default -1;

    @AttributeDefinition(name = "Default Tags", description = "Default tags if no tags are provided in URL.")
    String[] tags() default {};

    @AttributeDefinition(name = "Combine Tags with OR", description = "If true, will execute checks that have any of the given tags. If false, will only execute checks that have *all* of the given tags.")
    boolean combineTagsWithOr() default true;

    @AttributeDefinition(name = "Default Format", description = "Default format if format is not provided in URL",
            options = {
                    @Option(label = "HTML", value = HealthCheckExecutorServlet.FORMAT_HTML),
                    @Option(label = "JSON", value = HealthCheckExecutorServlet.FORMAT_JSON),
                    @Option(label = "JSONP", value = HealthCheckExecutorServlet.FORMAT_JSONP),
                    @Option(label = "TXT", value = HealthCheckExecutorServlet.FORMAT_TXT),
                    @Option(label = "VERBOSE TXT", value = HealthCheckExecutorServlet.FORMAT_VERBOSE_TXT)
            })
    String format() default HealthCheckExecutorServlet.FORMAT_HTML;

    @AttributeDefinition(name = "Allowed Formats", description = "Allow list for formats passed in via the URL",
            options = {
                    @Option(label = "HTML", value = HealthCheckExecutorServlet.FORMAT_HTML),
                    @Option(label = "JSON", value = HealthCheckExecutorServlet.FORMAT_JSON),
                    @Option(label = "JSONP", value = HealthCheckExecutorServlet.FORMAT_JSONP),
                    @Option(label = "TXT", value = HealthCheckExecutorServlet.FORMAT_TXT),
                    @Option(label = "VERBOSE TXT", value = HealthCheckExecutorServlet.FORMAT_VERBOSE_TXT)
            })
    String[] allowed_formats() default {
            HealthCheckExecutorServlet.FORMAT_HTML,
            HealthCheckExecutorServlet.FORMAT_JSON,
            HealthCheckExecutorServlet.FORMAT_JSONP,
            HealthCheckExecutorServlet.FORMAT_TXT,
            HealthCheckExecutorServlet.FORMAT_VERBOSE_TXT
    };

    @AttributeDefinition(name = "Disabled", description = "Allows to disable the servlet if required for security reasons")
    boolean disabled() default false;

    @AttributeDefinition(name = "CORS Access-Control-Allow-Origin", description = "Sets the Access-Control-Allow-Origin CORS header. If blank no header is sent.")
    String cors_accessControlAllowOrigin() default "*";

    @AttributeDefinition(name = "Disable Request Configuration", description = "If set, parameters passed in via the request are ignored (except for format)")
    boolean disable_request_configuration() default false;

    @AttributeDefinition
    String webconsole_configurationFactory_nameHint() default "{servletPath} default format:{format} default tags:{tags} ";
}
