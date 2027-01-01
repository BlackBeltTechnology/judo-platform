package hu.blackbelt.judo.platform.configuraton;

/*-
 * #%L
 * JUDO platform configuration templates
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
import org.hamcrest.Matcher;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.ops4j.pax.exam.spi.reactors.ExamReactorStrategy;
import org.ops4j.pax.exam.spi.reactors.PerMethod;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.service.cm.ConfigurationAdmin;

import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.platform.configuraton.TimeoutMatcherAssert.assertThatWithinSeconds;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.ops4j.pax.exam.CoreOptions.*;

@RunWith(PaxExam.class)
@ExamReactorStrategy(PerMethod.class)
@Slf4j
public class PlatformTemplatedConfigSetTest {

    private static final String CONFIGSET_PID = "configset";
    private static final String KARAF_HOME = "/karaf";
    public static final String PID = "pid";
    public static final String FACTORY_PID = "factoryPid";
    public static final String CONFIGSET = "configset";

    public static final String HEALTH_CHECK_EXECUTOR_IMPL = "org.apache.felix.hc.core.impl.executor.HealthCheckExecutorImpl";
    public static final String HEALTH_CHECK_EXECUTOR_SERVLET = "hu.blackbelt.judo.services.healthcheck.osgi.servlet.HealthCheckExecutorServlet";
    public static final String HEALTH_CHECK_MONITOR = "org.apache.felix.hc.core.impl.monitor.HealthCheckMonitor";
    public static final String JACKSON_PROVIDER = "hu.blackbelt.jaxrs.providers.JacksonProvider";
    public static final String DEFAULT_COERCER_FACTORY = "hu.blackbelt.mapper.impl.DefaultCoercerFactory";
    public static final String HEALTH_CHECK_ACTIVATOR = "hu.blackbelt.judo.services.healthcheck.osgi.HealthCheckActivator";
    public static final String UUIDIDENTIFIER_PROVIDER = "hu.blackbelt.judo.services.core.osgi.component.UUIDIdentifierProviderComponent";
    public static final String DAO_DATA_SOURCE_TO_RDBMS_DAOTRACKER = "hu.blackbelt.judo.services.dao.rdbms.osgi.RdbmsDaoActivator";
    public static final String SINGLE_DATASOURCE_RDBMS_DAO_ACTIVATOR = "hu.blackbelt.judo.services.dao.rdbms.osgi.SingleDatasourceRdbmsDaoActivator";
    public static final String KEYCLOAK_SECURITY_ACTIVATOR = "hu.blackbelt.judo.services.security.keycloak.osgi.KeycloakSecurityActivator";
    public static final String THREAD_CONTEXT_ACTIVATOR = "hu.blackbelt.judo.services.dispatcher.osgi.ThreadContextActivator";
    public static final String CXF_SECURITY_ACTIVATOR = "hu.blackbelt.judo.services.security.cxf.osgi.CxfSecurityActivator";
    public static final String ACCESS_MANAGER_SERVICE_ACTIVATOR = "hu.blackbelt.judo.services.accessmanager.osgi.AccessManagerServiceActivator";
    public static final String ESM_2_PSM_TRANSFORMATION_ESM_MODEL_TRACKER = "hu.blackbelt.judo.tatami.esm2psm.osgi.Esm2PsmTransformationEsmModelTracker";
    public static final String KEYCLOAK_CXF_SECURITY_ACTIVATOR = "hu.blackbelt.judo.services.security.keycloak.cxf.osgi.KeycloakCxfSecurityActivator";
    public static final String CXF_ACTIVATOR = "hu.blackbelt.judo.services.cxf.osgi.CxfActivator";
    public static final String WEB_APPLICATION_INDEX = "hu.blackbelt.judo.services.application.index.WebApplicationIndexServletBundleTracker";
    public static final String JOB_ACTIVATOR = "hu.blackbelt.judo.services.job.osgi.JobActivator";
    public static final String PSM_WORKFLOW_DEFAULT_PSM_MODEL_TRACKER = "hu.blackbelt.judo.tatami.workflow.osgi.PsmWorkflowDefaultPsmModelTracker";
    public static final String HSQLDB_DATA_SOURCE_INIT_TRACKER = "hu.blackbelt.judo.services.persistence.hsqldb.ModelDataSourceHsqldbInitTracker";
    public static final String HSQLDB_LIQUIBASE_DATABASE_SERVICE_TRACKER = "hu.blackbelt.judo.services.persistence.hsqldb.LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker";

    public static final String DISPATCHER_SERVICE_ACTIVATOR = "hu.blackbelt.judo.services.dispatcher.osgi.DispatcherServiceActivator";

    public static final String JAVA_MAIL_SENDER_ACTIVATOR = "hu.blackbelt.email.impl.JavaMailSenderActivator";
    private static final Map<String, String> DATABASE_TRACKERS = Map.of(
            "hsqldb", "hu.blackbelt.judo.services.persistence.hsqldb.LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker",
            "postgresql", "hu.blackbelt.judo.services.persistence.postgresql.LiquibaseModelToPostgresqlDatabaseServiceTracker");
    public static final String LOG_SMTP_SERVER = "hu.blackbelt.email.impl.LogSmtpServer";
    public static final String TRACKER_BASED_COMPONENT_ACTIVATOR = "hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator";


    @Inject
    private ConfigurationAdmin configAdmin;

    @Configuration
    public Option[] config() {
        System.getProperties().put("KARAF_HOME", KARAF_HOME);

        return options(
                cleanCaches(),

                systemPackage("org.w3c.dom.traversal;uses:=\"org.w3c.dom\";version=\"0.0.0.1\""),
                frameworkProperty("org.osgi.framework.system.capabilities.extra").value(
                        "osgi.ee;osgi.ee=JavaSE;version=11," +
                        "osgi.ee;osgi.ee=JavaSE;version=1.8," +
                        "osgi.ee;osgi.ee=JavaSE;version=1.6," +
                        "osgi.ee;osgi.ee=JavaSE;version=1.5," +
                        "osgi.ee;osgi.ee=JavaSE;version=1.4," +
                        "osgi.ee;osgi.ee=JavaSE;version=1.3"),
                /* Base container with XML support */
                // the versions of Karaf 4.5
                mavenBundle("jakarta.activation", "jakarta.activation-api", "2.1.4"),
                mavenBundle("jakarta.xml.bind", "jakarta.xml.bind-api", "4.0.6"),
                mavenBundle("com.sun.istack", "istack-commons-runtime", "4.1.3"),
                mavenBundle("org.glassfish.jaxb", "txw2", "4.0.10"),
                mavenBundle("org.glassfish.jaxb", "jaxb-core", "4.0.10"),
                mavenBundle("org.glassfish.jaxb", "jaxb-runtime", "4.0.10"),

                mavenBundle("org.osgi", "org.osgi.util.promise", "1.1.1"),
                mavenBundle("org.osgi", "org.osgi.util.function", "1.1.0"),
                mavenBundle("org.apache.felix", "org.apache.felix.scr", "2.1.20"),
                mavenBundle("org.apache.felix", "org.apache.felix.configadmin", "1.9.16"),
                mavenBundle("org.apache.felix", "org.apache.felix.eventadmin", "1.5.0"),

                mavenBundle("org.slf4j", "slf4j-api", "1.6.1"),
                mavenBundle("ch.qos.logback", "logback-core", "1.0.6"),
                mavenBundle("ch.qos.logback", "logback-classic", "1.0.6"),

                // JUnit, Hamcrast
                mavenBundle().groupId( "org.apache.servicemix.bundles" ).artifactId( "org.apache.servicemix.bundles.hamcrest" ).version( "1.3_1"),
                junitBundles(),

                // Dependencies
                mavenBundle("com.google.guava", "failureaccess", "1.0.1"),
                mavenBundle("com.google.guava", "guava", "30.0-jre"),
                mavenBundle("org.apache.servicemix.bundles", "org.apache.servicemix.bundles.jsr305", "3.0.2_1"),
                mavenBundle("org.apache.servicemix.bundles", "org.apache.servicemix.bundles.freemarker", "2.3.30_1"),

                mavenBundle("hu.blackbelt", "osgi-configuration-mapper").versionAsInProject(),
                bundle("reference:file:target/classes")

        );
    }

    @Test
    public void testEmptyConfigSet() throws Exception {
        org.osgi.service.cm.Configuration configuration = configAdmin.createFactoryConfiguration(CONFIGSET_PID, null);
        Dictionary props = new Hashtable();
        props.put("templatePath", "/judo-platform-config-templates");
        props.put("envPrefix", "JUDO_PLATFORM_");
        props.put("variableScopePrecedence", "environment,system,osgi");
        configuration.update(props);

        assertThatWithinSeconds(() -> getAllPids(), 10, healthcheckMatcher());
        assertThatWithinSeconds(() -> getAllPids(), 10, essentialMatcher());
        assertThatWithinSeconds(() -> getAllPids(), 10, modelTrackerMatcher());
        assertThatWithinSeconds(() -> getAllPids(), 10, securityMatcher());
        assertThatWithinSeconds(() -> getAllPids(), 10, hsqldbMatcher());

        assertThatWithinSeconds(() -> getAllPids(), 10, hasItem(hasProperty(PID, equalTo(JAVA_MAIL_SENDER_ACTIVATOR))));
        assertThatWithinSeconds(() -> getAllPids(), 10, hasItem(hasProperty(PID, equalTo(LOG_SMTP_SERVER))));
        assertThatWithinSeconds(() -> getAllPids(), 10, hasItem(hasProperty(PID, equalTo(DAO_DATA_SOURCE_TO_RDBMS_DAOTRACKER))));
        assertThatWithinSeconds(() -> getAllPids(), 10, hasItem(hasProperty(PID, equalTo(ESM_2_PSM_TRANSFORMATION_ESM_MODEL_TRACKER))));
        assertThatWithinSeconds(() -> getAllPids(), 10, hasItem(hasProperty(PID, equalTo(PSM_WORKFLOW_DEFAULT_PSM_MODEL_TRACKER))));

    }

    /*
    private Matcher emptyConfigSetMatcher() throws IOException, InvalidSyntaxException {

        return allOf(
                systemConfigMatcher(),
                securityMatcher(),
                hsqldbMatcher(),
                hasItem(hasProperty(PID, equalTo(JAVA_MAIL_SENDER_ACTIVATOR))),
                hasItem(hasProperty(PID, equalTo(LOG_SMTP_SERVER))),
                hasItem(hasProperty(PID, equalTo(DAO_DATA_SOURCE_TO_RDBMS_DAOTRACKER))),
                hasItem(hasProperty(PID, equalTo(ESM_2_PSM_TRANSFORMATION_ESM_MODEL_TRACKER))),
                hasItem(hasProperty(PID, equalTo(PSM_WORKFLOW_DEFAULT_PSM_MODEL_TRACKER)))
        );
    } */

    private Matcher hsqldbMatcher() throws IOException, InvalidSyntaxException {
        return allOf(
                hasItem(hasProperty(PID, equalTo(HSQLDB_DATA_SOURCE_INIT_TRACKER))),
                hasItem(hasProperty(PID, equalTo(HSQLDB_LIQUIBASE_DATABASE_SERVICE_TRACKER)))
        );
    }

    private Matcher mailConfigMatcher() throws IOException, InvalidSyntaxException {
        return allOf(
                hasItem(hasProperty(PID, equalTo(JAVA_MAIL_SENDER_ACTIVATOR))),
                hasItem(hasProperty(PID, equalTo(LOG_SMTP_SERVER)))
        );
    }


    private Matcher systemConfigMatcher() throws IOException, InvalidSyntaxException {

        return allOf(
                hasItem(hasProperty(FACTORY_PID, equalTo(CONFIGSET))),
                healthcheckMatcher(),
                essentialMatcher(),
                modelTrackerMatcher()
        );
    }

    private Matcher securityMatcher() {
        return allOf(
                hasItem(hasProperty(PID, equalTo(KEYCLOAK_SECURITY_ACTIVATOR))),
                hasItem(hasProperty(PID, equalTo(KEYCLOAK_CXF_SECURITY_ACTIVATOR))),
                hasItem(hasProperty(PID, equalTo(CXF_SECURITY_ACTIVATOR))),
                hasItem(hasProperty(PID, equalTo(ACCESS_MANAGER_SERVICE_ACTIVATOR)))
        );
    }


    private Matcher essentialMatcher() {
        return allOf(
                hasItem(hasProperty(PID, equalTo(JACKSON_PROVIDER))),
                hasItem(hasProperty(PID, equalTo(DEFAULT_COERCER_FACTORY))),
                hasItem(hasProperty(PID, equalTo(UUIDIDENTIFIER_PROVIDER))),
                hasItem(hasProperty(PID, equalTo(CXF_ACTIVATOR))),
                hasItem(hasProperty(PID, equalTo(JOB_ACTIVATOR))),
                hasItem(hasProperty(PID, equalTo(DISPATCHER_SERVICE_ACTIVATOR))),
                hasItem(hasProperty(PID, equalTo(THREAD_CONTEXT_ACTIVATOR)))
        );
    }

    private Matcher modelTrackerMatcher() {
        return allOf(
                hasItem(
                        allOf(hasProperty(FACTORY_PID,
                                equalTo(TRACKER_BASED_COMPONENT_ACTIVATOR)),
                                hasProperty("properties",
                                        IsDictionaryContaining.hasEntry(equalTo("sourceType"), equalTo("hu.blackbelt.judo.meta.asm.runtime.AsmModel"))))),
                hasItem(
                        allOf(hasProperty(FACTORY_PID,
                                equalTo(TRACKER_BASED_COMPONENT_ACTIVATOR)),
                                hasProperty("properties",
                                        IsDictionaryContaining.hasEntry(equalTo("sourceType"), equalTo("hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel")))))

        );
    }


    private Matcher healthcheckMatcher() {
        return allOf(
                hasItem(hasProperty(PID, equalTo(HEALTH_CHECK_EXECUTOR_IMPL))),
                hasItem(hasProperty(PID, equalTo(HEALTH_CHECK_EXECUTOR_SERVLET))),
                // it would occupy ForkJoinPool.commonPool. See change: JNG-6570.
                not(hasItem(hasProperty(PID, equalTo(HEALTH_CHECK_MONITOR)))),
                hasItem(hasProperty(PID, equalTo(HEALTH_CHECK_ACTIVATOR)))
                );
    }

    /**
     * The query model mode of the DAO activators: {@code auto} unless set. See change: persisted-query-model.
     */
    @Test
    public void testQueryModelModeDefaultsToAutoInBothDaoActivators() throws Exception {
        createConfigSet();
        assertThatWithinSeconds(() -> queryModelMode(DAO_DATA_SOURCE_TO_RDBMS_DAOTRACKER), 10, equalTo("auto"));

        createConfigSet("dao", "rdbms-dao-datasource-single");
        assertThatWithinSeconds(() -> queryModelMode(SINGLE_DATASOURCE_RDBMS_DAO_ACTIVATOR), 10, equalTo("auto"));
    }

    @Test
    public void testQueryModelModeIsSetFromTheConfigSetVariable() throws Exception {
        final org.osgi.service.cm.Configuration configuration = createConfigSet("queryModelMode", "load");
        assertThatWithinSeconds(() -> queryModelMode(DAO_DATA_SOURCE_TO_RDBMS_DAOTRACKER), 10, equalTo("load"));

        final Dictionary props = configuration.getProperties();
        props.put("dao", "rdbms-dao-datasource-single");
        props.put("queryModelMode", "build");
        configuration.update(props);
        assertThatWithinSeconds(() -> queryModelMode(SINGLE_DATASOURCE_RDBMS_DAO_ACTIVATOR), 10, equalTo("build"));
    }

    /**
     * Only the pools the platform installs can be selected. See change: JNG-6538.
     */
    @Test
    public void testHikariIsTheDefaultPool() throws Exception {
        for (String dialect : DATABASE_TRACKERS.keySet()) {
            createConfigSet("rdbmsDialect", dialect);
            assertThatWithinSeconds(() -> property(DATABASE_TRACKERS.get(dialect), "pax-jdbc.pool"), 10, equalTo("hikari"));
        }
    }

    @Test
    public void testDatabaseIsConfiguredWithoutPool() throws Exception {
        for (String dialect : DATABASE_TRACKERS.keySet()) {
            createConfigSet("rdbmsDialect", dialect, "rdbmsDbPool", "none");
            assertThatWithinSeconds(() -> property(DATABASE_TRACKERS.get(dialect), "pax-jdbc.xa"), 10, equalTo("false"));
            assertThat(property(DATABASE_TRACKERS.get(dialect), "pax-jdbc.pool"), nullValue());
        }
    }

    @Test
    public void testDatabaseIsNotConfiguredWithUnknownPool() throws Exception {
        for (String pool : new String[] {"dbcp2", "transx", "other"}) {
            assertDatabaseIsNotConfigured("rdbmsDbPool", pool);
        }
    }

    /** The transaction manager transx does not exist any more. See change: JNG-6556. */
    @Test
    public void testDatabaseIsNotConfiguredWithUnknownDatasourceFactory() throws Exception {
        for (String factory : new String[] {"transx", "other"}) {
            assertDatabaseIsNotConfigured("managedDatasourceFactory", factory);
        }
    }

    private void assertDatabaseIsNotConfigured(String name, String value) throws Exception {
        for (String dialect : DATABASE_TRACKERS.keySet()) {
            final org.osgi.service.cm.Configuration configuration = createConfigSet("rdbmsDialect", dialect, name, value);
            // the health check is configured after the same config set was processed
            assertThatWithinSeconds(() -> getAllPids(), 10, hasItem(hasProperty(PID, equalTo(HEALTH_CHECK_ACTIVATOR))));
            assertThatWithinSeconds(() -> queryModelMode(DAO_DATA_SOURCE_TO_RDBMS_DAOTRACKER), 10, equalTo("auto"));
            assertThat(property(DATABASE_TRACKERS.get(dialect), "pax-jdbc.xa"), nullValue());
            configuration.delete();
            assertThatWithinSeconds(() -> queryModelMode(DAO_DATA_SOURCE_TO_RDBMS_DAOTRACKER), 10, nullValue());
        }
    }

    /** Without a name HikariCP numbers the pools (HikariPool-1). See change: JNG-6540. */
    @Test
    public void testHikariPoolNameIsSetOnlyWhenConfigured() throws Exception {
        for (String dialect : DATABASE_TRACKERS.keySet()) {
            createConfigSet("rdbmsDialect", dialect);
            assertThatWithinSeconds(() -> property(DATABASE_TRACKERS.get(dialect), "pax-jdbc.pool"), 10, equalTo("hikari"));
            assertThat(property(DATABASE_TRACKERS.get(dialect), "pax-jdbc.hikari.poolName"), nullValue());

            createConfigSet("rdbmsDialect", dialect, "hikariPoolName", "orders");
            assertThatWithinSeconds(() -> property(DATABASE_TRACKERS.get(dialect), "pax-jdbc.hikari.poolName"), 10, equalTo("orders"));
        }
    }

    /** The component of the index page needs a configuration, without one there is no page. See change: JNG-6539. */
    @Test
    public void testIndexPageIsConfiguredByDefault() throws Exception {
        createConfigSet();
        assertThatWithinSeconds(() -> property(WEB_APPLICATION_INDEX, "webApplicationIndexRoot"), 10, equalTo("/apps"));
    }

    @Test
    public void testIndexPageIsNotConfiguredWhenSwitchedOff() throws Exception {
        createConfigSet("webApplicationIndex", "false");
        assertThatWithinSeconds(() -> queryModelMode(DAO_DATA_SOURCE_TO_RDBMS_DAOTRACKER), 10, equalTo("auto"));
        assertThatWithinSeconds(() -> getAllPids(), 10, hasItem(hasProperty(PID, equalTo(HEALTH_CHECK_ACTIVATOR))));
        // the config set is processed in one go: wait until no configuration was added for a second
        int before;
        do {
            before = getAllPids().size();
            Thread.sleep(1000);
        } while (getAllPids().size() != before);
        assertThat(property(WEB_APPLICATION_INDEX, "webApplicationIndexRoot"), nullValue());
    }

    /** The mapper pairs files by name. A condition without a template of the same name has no effect. */
    @Test
    public void testEveryConditionHasATemplate() {
        final String[] conditions = new File("src/main/resources/judo-platform-config-templates").list((dir, name) -> name.endsWith(".xml"));
        assertThat(conditions, notNullValue());
        assertThat(conditions.length, greaterThan(0));
        for (String condition : conditions) {
            final String template = condition.substring(0, condition.length() - ".xml".length()) + ".template";
            assertThat(template, new File("src/main/resources/judo-platform-config-templates", template).isFile(), is(true));
        }
    }

    private org.osgi.service.cm.Configuration createConfigSet(String... extraKeysAndValues) throws IOException {
        org.osgi.service.cm.Configuration configuration = configAdmin.createFactoryConfiguration(CONFIGSET_PID, null);
        Dictionary props = new Hashtable();
        props.put("templatePath", "/judo-platform-config-templates");
        props.put("envPrefix", "JUDO_PLATFORM_");
        props.put("variableScopePrecedence", "environment,system,osgi");
        for (int i = 0; i < extraKeysAndValues.length; i += 2) {
            props.put(extraKeysAndValues[i], extraKeysAndValues[i + 1]);
        }
        configuration.update(props);
        return configuration;
    }

    private String queryModelMode(String pid) throws IOException, InvalidSyntaxException {
        return property(pid, "queryModelMode");
    }

    private String property(String pid, String name) throws IOException, InvalidSyntaxException {
        return getAllPids().stream()
                .map(c -> propertyIfExists(c, pid, name))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    /** The mapper deletes configurations in the background: one of the list may be gone when it is read. */
    private static String propertyIfExists(org.osgi.service.cm.Configuration configuration, String pid, String name) {
        try {
            final Dictionary<String, Object> properties = pid.equals(configuration.getPid()) ? configuration.getProperties() : null;
            return properties == null ? null : (String) properties.get(name);
        } catch (IllegalStateException deleted) {
            return null;
        }
    }

    private Set<org.osgi.service.cm.Configuration> getAllPids() throws IOException, InvalidSyntaxException {
        final org.osgi.service.cm.Configuration[] configurations = configAdmin.listConfigurations(null);
        return configurations == null ? Set.of() : Arrays.stream(configurations).collect(Collectors.toSet());
    }
}
