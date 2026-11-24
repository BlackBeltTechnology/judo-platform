package hu.blackbelt.runtime.judo.platform.itest.persistence;

/*-
 * #%L
 * JUDO Platform Karaf itest
 * %%
 * Copyright (C) 2018 - 2024 BlackBelt Technology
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

import org.apache.karaf.features.FeaturesService;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.MethodSorters;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.ops4j.pax.exam.spi.reactors.ExamReactorStrategy;
import org.ops4j.pax.exam.spi.reactors.PerClass;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Filter;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.wiring.BundleWire;
import org.osgi.framework.wiring.BundleWiring;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.util.tracker.ServiceTracker;

import javax.inject.Inject;
import javax.sql.DataSource;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Dictionary;
import java.util.EnumSet;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.ops4j.pax.exam.CoreOptions.maven;
import static org.ops4j.pax.exam.CoreOptions.options;
import static org.ops4j.pax.exam.CoreOptions.systemProperty;
import static org.ops4j.pax.exam.CoreOptions.vmOption;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.configureConsole;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.editConfigurationFileExtend;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.editConfigurationFilePut;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.features;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.karafDistributionConfiguration;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.keepRuntimeFolder;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.logLevel;

/**
 * Karaf itest of the schema compatibility decision at startup (the {@code LiquibaseModelDataSourcePrehook}) on a file
 * HSQLDB: first start, restart with the identical model, restart with a changed model, and the upgrade of a Karaf that
 * already runs {@code judo-meta-rdbms} without Epsilon. The test imports no {@code hu.blackbelt.epsilon.*} class: the
 * decision is observed through the {@code SchemaIsReady} service, the model store table and the Karaf log only.
 *
 * <p>The persistence configurations (the HSQLDB server, which registers the pax-jdbc datasource, and the pre-hook
 * factory configuration) are created here, because the HSQLDB tracker moves the database path on every install. A
 * restart deletes and re-creates them over the same database file. One class, no inner or anonymous classes (a Pax Exam
 * probe carries only the test class). See change: rdbms-incremental-without-epsilon (TP-28, TP-29, TP-30, TP-37).</p>
 */
@RunWith(PaxExam.class)
@ExamReactorStrategy(PerClass.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class SchemaCompatibilityKarafTest {

    private static final String MODEL = SchemaModelBundles.MODEL;
    private static final String DATASOURCE_NAME = "hsqldb-" + MODEL;

    private static final String MODEL_BUNDLE_TRACKER = "hu.blackbelt.judo.services.model.bundle.deployer.ModelBundleTracker";
    private static final String HSQLDB_SERVER = "hu.blackbelt.judo.services.hsqldb.server.HsqldbServer";
    private static final String PREHOOK = "hu.blackbelt.judo.services.persistence.LiquibaseModelDataSourcePrehook";
    private static final String SCHEMA_IS_READY = "hu.blackbelt.judo.services.persistence.SchemaIsReady";
    private static final String META_RDBMS_BUNDLE = "hu.blackbelt.judo.meta.rdbms.osgi";
    private static final String CREATED_BY = "test.__createdBy";
    /** Epsilon packages hu.blackbelt.judo.meta.rdbms.osgi imports with resolution:=optional (execution.impl is the one the ETL check uses). */
    private static final List<String> EPSILON_IMPORTS_OF_META_RDBMS = java.util.Arrays.asList(
            "hu.blackbelt.epsilon.runtime.execution.impl", "org.eclipse.epsilon.common.util");

    private static final long READY_TIMEOUT_MS = 60_000;
    private static final long REPORT_TIMEOUT_MS = 60_000;
    private static final long QUIET_MS = 5_000;

    // state of the container, kept over the test methods of the class
    private static boolean baseConfigured;
    private static Bundle modelBundle;
    private static int port;

    @Inject
    private BundleContext bundleContext;

    @Inject
    private FeaturesService featuresService;

    // ---------------------------------------------------------------------------------------------------------------
    // Container configuration (driver JVM)
    // ---------------------------------------------------------------------------------------------------------------

    @Configuration
    public Option[] config() throws Exception {
        final File workDir = workDirOfDriver();
        for (SchemaModelBundles.Shape shape : SchemaModelBundles.Shape.values()) {
            SchemaModelBundles.bundle(workDir, shape);
        }

        final String karafVersion = System.getProperty("karafVersion");
        final String featuresVersion = System.getProperty("karafFeaturesVersion");
        final String platformVersion = System.getProperty("platformVersion");
        final String[] repositories = new String[]{
                "mvn:org.apache.karaf.features/spring-legacy/" + karafVersion + "/xml/features",
                "mvn:org.apache.karaf.features/enterprise/" + karafVersion + "/xml/features",
                "mvn:org.apache.karaf.features/specs/" + karafVersion + "/xml/features",
                "mvn:org.apache.cxf.karaf/apache-cxf/" + System.getProperty("cxfVersion", "3.6.8") + "/xml/features",
                "mvn:org.ops4j.pax.transx/pax-transx-features/" + System.getProperty("transxVersion") + "/xml/features",
                "mvn:org.apache.karaf.decanter/apache-karaf-decanter/" + System.getProperty("decanterVersion") + "/xml/features",
                "mvn:hu.blackbelt.osgi.utils/features/" + System.getProperty("osgiUtilsVersion") + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/bouncycastle-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/apache-commons-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/apache-arrow-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/apache-httpclient-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/apache-poi-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/google-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/antlr-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/javassist-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/subethamail-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/jdbc-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/eclipse-emf-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/tinybundles-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/jackson-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/eclipse-epsilon-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/eclipse-xtext-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/jasperreports-features/" + featuresVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/xdocreport-features/" + featuresVersion + "/xml/features",
        };

        final List<Option> options = new ArrayList<>(java.util.Arrays.asList(
                karafDistributionConfiguration()
                        .frameworkUrl(maven().groupId("org.apache.karaf").artifactId("apache-karaf").type("zip").versionAsInProject())
                        .karafVersion(karafVersion)
                        .unpackDirectory(new File("target", "exam"))
                        .useDeployFolder(false),
                keepRuntimeFolder(),
                logLevel(org.ops4j.pax.exam.karaf.options.LogLevelOption.LogLevel.INFO),
                configureConsole().ignoreLocalConsole(),
                systemProperty("schemaCompatWorkDir").value(workDir.getPath()),
                systemProperty("pax.exam.osgi.unresolved.fail").value("true"),
                vmOption("--add-reads=java.xml=java.logging"),
                vmOption("--add-exports=java.base/org.apache.karaf.specs.locator=java.xml,ALL-UNNAMED"),
                vmOption("--patch-module"),
                vmOption("java.base=lib/endorsed/org.apache.karaf.specs.locator-" + karafVersion + ".jar"),
                vmOption("--patch-module"),
                vmOption("java.xml=lib/endorsed/org.apache.karaf.specs.java.xml-" + karafVersion + ".jar"),
                vmOption("--add-opens"), vmOption("java.base/java.security=ALL-UNNAMED"),
                vmOption("--add-opens"), vmOption("java.base/java.net=ALL-UNNAMED"),
                vmOption("--add-opens"), vmOption("java.base/java.lang=ALL-UNNAMED"),
                vmOption("--add-opens"), vmOption("java.base/java.util=ALL-UNNAMED"),
                vmOption("--add-opens"), vmOption("java.base/jdk.internal.reflect=ALL-UNNAMED"),
                vmOption("--add-opens"), vmOption("java.naming/javax.naming.spi=ALL-UNNAMED"),
                vmOption("--add-opens"), vmOption("java.rmi/sun.rmi.transport.tcp=ALL-UNNAMED"),
                vmOption("--add-exports=java.base/sun.net.www.protocol.http=ALL-UNNAMED"),
                vmOption("--add-exports=java.base/sun.net.www.protocol.https=ALL-UNNAMED"),
                vmOption("--add-exports=java.base/sun.net.www.protocol.jar=ALL-UNNAMED"),
                vmOption("--add-exports=jdk.naming.rmi/com.sun.jndi.url.rmi=ALL-UNNAMED"),
                vmOption("-classpath"),
                vmOption("lib/jdk9plus/*" + File.pathSeparator + "lib/boot/*" + File.pathSeparator + "lib/endorsed/*"),
                vmOption("-Xmx2048M"),
                vmOption("-Djava.awt.headless=true"),
                vmOption("-Dfile.encoding=UTF8")));
        // only the features under test are installed, not the whole platform: its services are wired by the DS configuration below
        options.add(editConfigurationFilePut("etc/org.apache.karaf.features.cfg", "serviceRequirements", "disable"));
        options.add(editConfigurationFilePut("etc/org.ops4j.pax.web.cfg", "org.osgi.service.http.port", Integer.toString(freePort())));
        for (String repository : repositories) {
            options.add(editConfigurationFileExtend("etc/org.apache.karaf.features.cfg", "featuresRepositories", repository));
        }
        // Only the model deployer is installed at boot (it brings judo-meta-rdbms, without Epsilon). The persistence
        // features are installed by the tests (TP-37 installs them on a running Karaf).
        options.add(features(maven().groupId("hu.blackbelt.judo.platform").artifactId("judo-platform-karaf-features")
                        .version(platformVersion).type("xml").classifier("features"),
                "(wrap)", "scr", "http", "eventadmin", "antlr3",
                "judo-platform-bundle-model-deployer",
                // the platform default pool (config template: pax-jdbc.pool=hikari): the model store reads its BLOB entries
                // after the pre-hook connection is closed, which needs a pooled datasource
                "judo-platform-pool-hikari"));
        return options.toArray(new Option[0]);
    }

    private static File workDirOfDriver() {
        return new File(System.getProperty("schemaCompatWorkDir", "target/schema-compat-itest")).getAbsoluteFile();
    }

    private static int freePort() throws IOException {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // TP-37: upgrade of a running Karaf (runs first: it needs judo-meta-rdbms resolved without Epsilon)
    // ---------------------------------------------------------------------------------------------------------------

    /**
     * TP-37 [ST resolved-without to rewired]: judo-meta-rdbms is installed without Epsilon (its Epsilon imports are
     * optional, so it resolves unwired). Installing the persistence feature through the FeaturesService brings the
     * epsilon-runtime feature, and the bundle is rewired. The TP-29 flow then registers SchemaIsReady.
     */
    @Test
    public void t01_upgradeRewiresMetaRdbmsOptionalEpsilonImports() throws Exception {
        configureBase();
        assertNotNull("feature judo-meta-rdbms exists", featuresService.getFeature("judo-meta-rdbms"));
        assertTrue("feature judo-meta-rdbms is installed", featuresService.isInstalled(featuresService.getFeature("judo-meta-rdbms")));

        final Bundle metaRdbms = bundle(META_RDBMS_BUNDLE);
        assertNotNull(META_RDBMS_BUNDLE + " is installed", metaRdbms);
        assertTrue(META_RDBMS_BUNDLE + " is resolved", metaRdbms.getState() >= Bundle.RESOLVED);
        assertTrue("no Epsilon bundle before: " + epsilonBundles(), epsilonBundles().isEmpty());
        for (String epsilonImport : EPSILON_IMPORTS_OF_META_RDBMS) {
            assertFalse("not wired to " + epsilonImport + " before: " + importedPackages(metaRdbms), importedPackages(metaRdbms).contains(epsilonImport));
        }

        featuresService.installFeature("judo-services-persistence-hsqldb", EnumSet.noneOf(FeaturesService.Option.class));

        await("hu.blackbelt.judo.meta.rdbms.osgi wired to its Epsilon imports", () ->
                importedPackages(bundle(META_RDBMS_BUNDLE)).containsAll(EPSILON_IMPORTS_OF_META_RDBMS) ? Boolean.TRUE : null, READY_TIMEOUT_MS);
        // the execution bundle the meta bundle is now wired to brings the Epsilon ETL
        assertTrue("the Epsilon execution bundle is wired to org.eclipse.epsilon.etl: " + importedPackages(bundle("hu.blackbelt.epsilon.runtime-execution")),
                importedPackages(bundle("hu.blackbelt.epsilon.runtime-execution")).contains("org.eclipse.epsilon.etl"));
        assertFalse("Epsilon bundles are installed after: " + epsilonBundles(), epsilonBundles().isEmpty());

        // the TP-29 flow on the upgraded Karaf: first start, then restart with the identical model
        resetPersistence();
        deleteDatabase("db-upgrade");
        installModel(SchemaModelBundles.Shape.BASE);
        startPersistence("db-upgrade");
        assertTrue("SchemaIsReady after the first start", schemaIsReady());
        stopPersistence();
        final long mark = logSize();
        startPersistence("db-upgrade");
        assertTrue("SchemaIsReady after the restart", schemaIsReady());
        assertEquals("no ERROR from the pre-hook: " + persistenceErrors(mark), 0, persistenceErrors(mark).size());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // TP-28 / TP-29 / TP-30
    // ---------------------------------------------------------------------------------------------------------------

    /** TP-28 [ST empty to stored]: the first start over an empty file database stores the version and is ready. */
    @Test
    public void t02_firstStartStoresVersionAndIsReady() throws Exception {
        configureBase();
        resetPersistence();
        deleteDatabase("db-main");
        installModel(SchemaModelBundles.Shape.BASE);
        final long mark = logSize();

        startPersistence("db-main");

        assertTrue("SchemaIsReady after the first start", schemaIsReady());
        assertEquals("the version row is stored", 1, modelVersionRows());
        final String log = logSince(mark);
        assertFalse("no comparison is logged: " + log, log.contains("There are RDBMS model changes which have not been applied"));
        assertEquals("no ERROR from the pre-hook: " + persistenceErrors(mark), 0, persistenceErrors(mark).size());
    }

    /** TP-29 [ST stored to identical]: the restart over the stored database with the identical model is ready. */
    @Test
    public void t03_restartWithIdenticalModelIsReadyWithoutErrors() throws Exception {
        configureBase();
        resetPersistence();
        installModel(SchemaModelBundles.Shape.BASE);
        final long mark = logSize();

        startPersistence("db-main");

        assertTrue("SchemaIsReady after the restart", schemaIsReady());
        Thread.sleep(QUIET_MS);
        assertEquals("the version row is still the only one", 1, modelVersionRows());
        assertEquals("no ERROR from the pre-hook: " + persistenceErrors(mark), 0, persistenceErrors(mark).size());
    }

    /** TP-30 [ST stored to changed]: the restart with the model plus one column is not ready, and the report is logged. */
    @Test
    public void t04_restartWithChangedModelIsNotReadyAndLogsTheReport() throws Exception {
        configureBase();
        resetPersistence();
        installModel(SchemaModelBundles.Shape.EXTRA_COLUMN);
        final long mark = logSize();

        startPersistence("db-main");

        await("the model change report in the log", () -> {
            try {
                final String sinceMark = logSince(mark);
                return sinceMark.contains("There are RDBMS model changes which have not been applied")
                        && sinceMark.contains("Could not find compatible schema model") ? Boolean.TRUE : null;
            } catch (IOException e) {
                return null;
            }
        }, REPORT_TIMEOUT_MS);
        final String log = logSince(mark);
        assertFalse("the failure is logged at ERROR level (positive control of the 0-ERROR filter)", persistenceErrors(mark).isEmpty());
        assertTrue("the report names the table of the changed entity: " + log, log.contains("T_SCHEMACOMPAT_PERSON"));
        assertTrue("the failure is logged as a missing compatible schema: " + log, log.contains("Could not find compatible schema model"));
        assertFalse("the check ran, it did not fail with an Error: " + log, log.contains("RDBMS schema compatibility check could not run"));
        Thread.sleep(QUIET_MS);
        assertFalse("no SchemaIsReady for a changed model", schemaIsReadyNow());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Persistence start / stop (the restart = delete and re-create the HSQLDB server / pax-jdbc datasource configuration
    // and the pre-hook configuration over the same database file)
    // ---------------------------------------------------------------------------------------------------------------

    private void startPersistence(final String databaseDirectory) throws Exception {
        final File databaseFile = new File(new File(new File(System.getProperty("schemaCompatWorkDir"), "db"), databaseDirectory), "db");
        databaseFile.getParentFile().mkdirs();
        final String databaseName = MODEL + "-1.0.0";
        port = freePort();
        final ConfigurationAdmin cm = configurationAdmin();
        cm.createFactoryConfiguration(HSQLDB_SERVER, "?").update(properties(
                "dataSourceName", DATASOURCE_NAME,
                "databaseName", databaseName,
                "databasePath", databaseFile.getPath(),
                "port", Integer.valueOf(port),
                "pax-jdbc.ops4j.preHook", DATASOURCE_NAME,
                "pax-jdbc.osgi.jdbc.driver.name", "org.hsqldb.hsqldb-native",
                "pax-jdbc.url", "jdbc:hsqldb:hsql://localhost:" + port + "/" + databaseName,
                "pax-jdbc.databaseName", databaseName,
                "pax-jdbc.user", "sa",
                "pax-jdbc.xa", "false",
                "pax-jdbc.pool", "hikari",
                "pax-jdbc.judo.model.name", MODEL,
                CREATED_BY, getClass().getName()));
        // schemaRetryMaxAttempts=1: test runtime only, a real incompatibility must not wait for 1000 retries
        cm.createFactoryConfiguration(PREHOOK, "?").update(properties(
                "name", DATASOURCE_NAME,
                "dialect", "hsqldb",
                "ignoreVersionCheck", Boolean.FALSE,
                "schemaRetryMaxAttempts", Integer.valueOf(1),
                "schemaRetryExponentialBackoff", Boolean.TRUE,
                "schemaRetryWaitDuration", Long.valueOf(1000L),
                "modelStoreInitScriptBundleSymbolicName", bundle("judo-services-persistence-hsqldb").getSymbolicName(),
                "rdbmsModel.target", "(name=" + MODEL + ")",
                "liquibaseModel.target", "(name=" + MODEL + ")",
                CREATED_BY, getClass().getName()));
    }

    private void stopPersistence() throws Exception {
        deleteConfigurations("(&(service.factoryPid=" + PREHOOK + ")(" + CREATED_BY + "=" + getClass().getName() + "))");
        deleteConfigurations("(&(service.factoryPid=" + HSQLDB_SERVER + ")(" + CREATED_BY + "=" + getClass().getName() + "))");
        await("the pre-hook SchemaIsReady and the datasource are gone", () ->
                !schemaIsReadyNow() && dataSources().isEmpty() ? Boolean.TRUE : null, READY_TIMEOUT_MS);
    }

    private void resetPersistence() throws Exception {
        stopPersistence();
        if (modelBundle != null) {
            if (modelBundle.getState() != Bundle.UNINSTALLED) {
                modelBundle.uninstall();
            }
            modelBundle = null;
        }
    }

    private void installModel(final SchemaModelBundles.Shape shape) throws Exception {
        final File jar = new File(new File(System.getProperty("schemaCompatWorkDir"), "bundles"),
                MODEL + "-" + shape.name().toLowerCase() + ".jar");
        assertTrue(jar + " exists", jar.isFile());
        modelBundle = bundleContext.installBundle(jar.toURI().toString());
        modelBundle.start();
        await("the RdbmsModel and LiquibaseModel services of " + MODEL, () ->
                bundleContext.getServiceReferences("hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel", "(name=" + MODEL + ")") != null
                        && bundleContext.getServiceReferences("hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel", "(name=" + MODEL + ")") != null
                        ? Boolean.TRUE : null, READY_TIMEOUT_MS);
    }

    private static void deleteDatabase(final String databaseDirectory) throws IOException {
        final File directory = new File(new File(System.getProperty("schemaCompatWorkDir"), "db"), databaseDirectory);
        if (directory.exists()) {
            try (java.util.stream.Stream<java.nio.file.Path> files = Files.walk(directory.toPath())) {
                files.sorted(java.util.Comparator.reverseOrder()).map(java.nio.file.Path::toFile).forEach(File::delete);
            }
        }
    }

    private void configureBase() throws Exception {
        if (baseConfigured) {
            return;
        }
        configurationAdmin().getConfiguration(MODEL_BUNDLE_TRACKER, "?").update(properties("dialects", "hsqldb"));
        baseConfigured = true;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Observation
    // ---------------------------------------------------------------------------------------------------------------

    private Filter schemaIsReadyFilter() throws Exception {
        return bundleContext.createFilter("(&(objectClass=" + SCHEMA_IS_READY + ")(judo.model.name=" + MODEL + "))");
    }

    /** @return true when the SchemaIsReady service of the model is registered within the ready timeout */
    private boolean schemaIsReady() throws Exception {
        final ServiceTracker<Object, Object> tracker = new ServiceTracker<>(bundleContext, schemaIsReadyFilter(), null);
        tracker.open();
        try {
            return tracker.waitForService(READY_TIMEOUT_MS) != null;
        } finally {
            tracker.close();
        }
    }

    private boolean schemaIsReadyNow() throws Exception {
        final ServiceReference<?>[] references = bundleContext.getServiceReferences(SCHEMA_IS_READY, "(judo.model.name=" + MODEL + ")");
        return references != null && references.length > 0;
    }

    private Collection<ServiceReference<DataSource>> dataSources() throws Exception {
        return bundleContext.getServiceReferences(DataSource.class, "(dataSourceName=" + DATASOURCE_NAME + ")");
    }

    /** @return the number of stored versions of the model (one {@code rdbms} entry per version in JUDO_MODEL_VERSIONS) */
    private int modelVersionRows() throws Exception {
        final ServiceReference<DataSource> reference = await("the datasource " + DATASOURCE_NAME, () -> {
            final Collection<ServiceReference<DataSource>> references = dataSources();
            return references.isEmpty() ? null : references.iterator().next();
        }, READY_TIMEOUT_MS);
        final DataSource dataSource = bundleContext.getService(reference);
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM JUDO_MODEL_VERSIONS WHERE NAME = '" + MODEL + "' AND TYPE = 'rdbms'")) {
            assertTrue(resultSet.next());
            return resultSet.getInt(1);
        } finally {
            bundleContext.ungetService(reference);
        }
    }

    private List<String> importedPackages(final Bundle bundle) {
        final BundleWiring wiring = bundle.adapt(BundleWiring.class);
        final List<String> packages = new ArrayList<>();
        for (BundleWire wire : wiring.getRequiredWires("osgi.wiring.package")) {
            packages.add((String) wire.getCapability().getAttributes().get("osgi.wiring.package"));
        }
        return packages;
    }

    private List<String> epsilonBundles() {
        final List<String> epsilon = new ArrayList<>();
        for (Bundle bundle : bundleContext.getBundles()) {
            final String name = bundle.getSymbolicName();
            if (name != null && (name.startsWith("hu.blackbelt.epsilon") || name.startsWith("org.eclipse.epsilon"))) {
                epsilon.add(name);
            }
        }
        return epsilon;
    }

    private Bundle bundle(final String symbolicName) {
        for (Bundle bundle : bundleContext.getBundles()) {
            if (bundle.getSymbolicName() != null && bundle.getSymbolicName().endsWith(symbolicName)) {
                return bundle;
            }
        }
        return null;
    }

    private ConfigurationAdmin configurationAdmin() {
        return bundleContext.getService(bundleContext.getServiceReference(ConfigurationAdmin.class));
    }

    private void deleteConfigurations(final String filter) throws Exception {
        final org.osgi.service.cm.Configuration[] configurations = configurationAdmin().listConfigurations(filter);
        if (configurations != null) {
            for (org.osgi.service.cm.Configuration configuration : configurations) {
                configuration.delete();
            }
        }
    }

    private static Dictionary<String, Object> properties(final Object... keyValues) {
        final Dictionary<String, Object> properties = new Hashtable<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            properties.put((String) keyValues[i], keyValues[i + 1]);
        }
        return properties;
    }

    private static <T> T await(final String what, final Callable<T> condition, final long timeoutMs) throws Exception {
        final long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            final T value = condition.call();
            if (value != null) {
                return value;
            }
            Thread.sleep(500);
        }
        throw new AssertionError("Timed out waiting for " + what);
    }

    // ---- karaf.log
    private static File logFile() {
        return new File(System.getProperty("karaf.data"), "log/karaf.log");
    }

    private static long logSize() {
        return logFile().length();
    }

    private static String logSince(final long mark) throws IOException {
        final byte[] bytes = Files.readAllBytes(logFile().toPath());
        return new String(bytes, (int) Math.min(mark, bytes.length), (int) Math.max(0, bytes.length - mark), StandardCharsets.UTF_8);
    }

    /** The ERROR lines logged by the persistence bundle (logger package hu.blackbelt.judo.services.persistence) since the mark. */
    private static List<String> persistenceErrors(final long mark) throws IOException {
        return logSince(mark).lines()
                .filter(l -> l.contains("| ERROR |"))
                .filter(l -> l.contains(" - hu.blackbelt.judo.platform.judo-services-persistence - "))
                .collect(Collectors.toList());
    }
}
