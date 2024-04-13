package hu.blackbelt.judo.services.hsqldb.server;

/*-
 * #%L
 * JUDO services embedded HSQLDB server (for debugging).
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

import lombok.extern.slf4j.Slf4j;
import org.hsqldb.Server;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Map;

/**
 * Create HSQLDB Server over TCP. It is registering the DataSource also over {@link org.osgi.service.cm.ConfigurationAdmin}.
 */
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, service = HsqldbServer.class)
@Designate(ocd = HsqldbServer.Config.class)
@Slf4j
public class HsqldbServer {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "DataSource name")
        String dataSourceName();

        @AttributeDefinition(name = "Database name")
        String databaseName();

        @AttributeDefinition(name = "Database path")
        String databasePath();

        @AttributeDefinition(required = false, name = "Port", type = AttributeType.INTEGER)
        int port() default 9001;
    }

    public static final String DELEGATED_PROPERTY_KEY_PREFIX = "pax-jdbc.";
    public static final String CREATED_BY_HSQLDB_SERVER_KEY = ".__created_by_hsqldb_server";

    private Server server;
    private String dataSourceName;

    @Reference
    ConfigurationAdmin configAdmin;

    @Activate
    void start(Config config, Map<String, Object> dynamicConfig) throws IOException {
        log.info("Starting HSQLDB Server");

        dataSourceName = config.dataSourceName();

        server = new Server();
        server.setLogWriter(new PrintWriter(new LogStream(log, LogStream.Level.INFO)));
        server.setErrWriter(new PrintWriter(new LogStream(log, LogStream.Level.ERROR)));
        server.setTrace(false);
        server.setSilent(true);
        server.setDatabaseName(0, config.databaseName());
        server.setDatabasePath(0, config.databasePath());
        server.setPort(config.port());
        server.setNoSystemExit(true);
        server.start();

        final Dictionary<String, Object> props = new Hashtable<>();
        dynamicConfig.forEach((k, v) -> {
            if (k.startsWith(DELEGATED_PROPERTY_KEY_PREFIX)) {
                props.put(k.substring(DELEGATED_PROPERTY_KEY_PREFIX.length()), v);
            }
        });
        props.put("dataSourceName", dataSourceName);
        props.put(CREATED_BY_HSQLDB_SERVER_KEY, "true");

        final Configuration cfg = configAdmin.createFactoryConfiguration("org.ops4j.datasource", "?");
        cfg.update(props);
    }

    @Deactivate
    void deactivate(Map<String, Object> props) throws IOException {
        log.info("Stopping HSQLDB Server");

        try {
            final Configuration[] cfgsToDelete = configAdmin.listConfigurations("(&(service.factoryPid=org.ops4j.datasource)(dataSourceName=" + dataSourceName + ")(" + CREATED_BY_HSQLDB_SERVER_KEY + "=true))");

            if (cfgsToDelete != null) {
                for (final Configuration c : cfgsToDelete) {
                    c.delete();

                    log.debug("Datasource '{}' removed.", dataSourceName);
                }
            } else {
                log.warn("No configuration found for datasource: " + dataSourceName);
            }
        } catch (InvalidSyntaxException ex) {
            log.error("Invalid datasource name: " + dataSourceName, ex);
        }

        if (server != null) {
            server.stop();
            server = null;
        }
    }
}
