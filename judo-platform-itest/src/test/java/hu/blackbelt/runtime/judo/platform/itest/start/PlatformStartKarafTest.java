package hu.blackbelt.runtime.judo.platform.itest.start;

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
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceReference;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.runtime.ServiceComponentRuntime;
import org.osgi.service.component.runtime.dto.ComponentConfigurationDTO;
import org.osgi.service.component.runtime.dto.ComponentDescriptionDTO;

import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.ops4j.pax.exam.CoreOptions.environment;
import static org.ops4j.pax.exam.CoreOptions.maven;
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
 * Starts the default feature set of the platform without an application: every bundle resolves and starts, and the components
 * that do not depend on a model are active. A missing {@code Import-Package} shows only here, not when compiling.
 * See change: karaf45-jakarta-runtime (TP-1).
 */
@RunWith(PaxExam.class)
@ExamReactorStrategy(PerClass.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class PlatformStartKarafTest {

    private static final long TIMEOUT_MS = 120_000;

    /** {@code ComponentConfigurationDTO.FAILED_ACTIVATION} of OSGi 7, the test compiles against an older one. */
    private static final int FAILED_ACTIVATION = 16;

    /** Components of the default configuration that need no model. */
    private static final String[] MANDATORY_COMPONENTS = {
            "hu.blackbelt.jaxrs.ApplicationManager",
            "hu.blackbelt.jaxrs.CxfServerManager",
            "hu.blackbelt.jaxrs.providers.JacksonProvider",
            "hu.blackbelt.judo.services.application.index.WebApplicationIndexServletBundleTracker",
            "hu.blackbelt.judo.services.core.osgi.component.UUIDIdentifierProviderComponent",
            "hu.blackbelt.judo.services.healthcheck.osgi.servlet.HealthCheckExecutorServlet",
            "hu.blackbelt.judo.services.model.bundle.deployer.ModelBundleTracker",
            "hu.blackbelt.mapper.impl.DefaultCoercerFactory",
            "org.apache.felix.hc.core.impl.executor.HealthCheckExecutorImpl"
    };

    @Inject
    private BundleContext bundleContext;

    @Configuration
    public Option[] config() throws Exception {
        final String karafVersion = System.getProperty("karafVersion");
        final String featuresVersion = System.getProperty("karafFeaturesVersion");
        final String platformVersion = System.getProperty("platformVersion");
        final String httpPort = Integer.toString(freePort());
        final String[] repositories = new String[]{
                "mvn:hu.blackbelt.judo.platform/judo-platform-karaf-features/" + platformVersion + "/xml/features-spring-legacy",
                "mvn:org.apache.karaf.features/enterprise/" + karafVersion + "/xml/features",
                "mvn:org.apache.karaf.features/specs/" + karafVersion + "/xml/features",
                "mvn:hu.blackbelt.karaf.features/apache-cxf-features/" + featuresVersion + "/xml/features",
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
                systemProperty("itestHttpPort").value(httpPort),
                // applications are model bundles, as in the Postman tests
                environment("JUDO_PLATFORM_MODEL_PIPELINE=all-in-bundle"),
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
                vmOption("lib/jdk9plus/*" + File.pathSeparator + "lib/boot/*"),
                vmOption("-Xmx2048M"),
                vmOption("-Djava.awt.headless=true"),
                vmOption("-Dfile.encoding=UTF8")));
        // no application is deployed, so the services of a model are missing
        options.add(editConfigurationFilePut("etc/org.apache.karaf.features.cfg", "serviceRequirements", "disable"));
        options.add(editConfigurationFilePut("etc/org.ops4j.pax.web.cfg", "org.osgi.service.http.port", httpPort));
        for (String repository : repositories) {
            options.add(editConfigurationFileExtend("etc/org.apache.karaf.features.cfg", "featuresRepositories", repository));
        }
        options.add(features(maven().groupId("hu.blackbelt.judo.platform").artifactId("judo-platform-karaf-features")
                        .version(platformVersion).type("xml").classifier("features"),
                "(wrap)", "scr", "http", "eventadmin", "judo-platform-default"));
        return options.toArray(new Option[0]);
    }

    private static int freePort() throws IOException {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    @Test
    public void t01_everyBundleIsResolvedAndStarted() throws Exception {
        assertTrue("the platform is installed", java.util.Arrays.stream(bundleContext.getBundles())
                .anyMatch(bundle -> "hu.blackbelt.judo.platform.judo-services-healthcheck-osgi".equals(bundle.getSymbolicName())));

        Set<String> wrong = notStarted();
        for (long end = System.currentTimeMillis() + TIMEOUT_MS; !wrong.isEmpty() && System.currentTimeMillis() < end; wrong = notStarted()) {
            Thread.sleep(500);
        }
        assertEquals("bundles that are not started", new TreeSet<String>(), wrong);
    }

    @Test
    public void t02_mandatoryComponentsAreActive() throws Exception {
        final ServiceReference<ServiceComponentRuntime> reference = bundleContext.getServiceReference(ServiceComponentRuntime.class);
        final ServiceComponentRuntime scr = bundleContext.getService(reference);

        Set<String> missing = inactive(scr);
        for (long end = System.currentTimeMillis() + TIMEOUT_MS; !missing.isEmpty() && System.currentTimeMillis() < end; missing = inactive(scr)) {
            Thread.sleep(500);
        }
        assertEquals("components that are not active", new TreeSet<String>(), missing);

        final Set<String> failed = new TreeSet<>();
        for (ComponentDescriptionDTO component : scr.getComponentDescriptionDTOs()) {
            for (ComponentConfigurationDTO configuration : scr.getComponentConfigurationDTOs(component)) {
                if (configuration.state == FAILED_ACTIVATION) {
                    failed.add(component.name);
                }
            }
        }
        assertEquals("components whose activation failed", new TreeSet<String>(), failed);
    }

    /** The servlet is registered at the Jakarta web server. */
    @Test
    public void t03_healthCheckAnswers() throws Exception {
        final URL url = new URL("http://localhost:" + System.getProperty("itestHttpPort") + "/system/health.txt");
        int status = 0;
        for (long end = System.currentTimeMillis() + TIMEOUT_MS; status != 200 && System.currentTimeMillis() < end; ) {
            try {
                status = ((HttpURLConnection) url.openConnection()).getResponseCode();
            } catch (IOException e) {
                // the port is not open yet
            }
            Thread.sleep(500);
        }
        assertEquals(url.toString(), 200, status);
    }

    /** The cache of Jetty answers parallel requests with errors or wrong content, so the platform switches it off and keeps the other settings. */
    @Test
    public void t04_staticFilesAreNotCached() throws Exception {
        final ConfigurationAdmin configurations = bundleContext.getService(bundleContext.getServiceReference(ConfigurationAdmin.class));
        final Dictionary<String, Object> web = configurations.getConfiguration("org.ops4j.pax.web", null).getProperties();
        assertEquals("0", web.get("org.ops4j.pax.web.resource.cache.maxEntries"));
        assertEquals(System.getProperty("itestHttpPort"), web.get("org.osgi.service.http.port"));
    }

    private Set<String> notStarted() {
        final Set<String> result = new TreeSet<>();
        for (Bundle bundle : bundleContext.getBundles()) {
            final boolean fragment = bundle.getHeaders().get(Constants.FRAGMENT_HOST) != null;
            // a bundle with lazy activation stays in STARTING
            final boolean started = bundle.getState() == Bundle.ACTIVE
                    || bundle.getState() == Bundle.STARTING && bundle.getHeaders().get(Constants.BUNDLE_ACTIVATIONPOLICY) != null;
            if (fragment ? bundle.getState() != Bundle.RESOLVED : !started) {
                result.add(bundle.getSymbolicName() + "/" + bundle.getVersion() + " state " + bundle.getState());
            }
        }
        return result;
    }

    private static Set<String> inactive(final ServiceComponentRuntime scr) {
        final Set<String> result = new TreeSet<>(java.util.Arrays.asList(MANDATORY_COMPONENTS));
        for (ComponentDescriptionDTO component : scr.getComponentDescriptionDTOs()) {
            for (ComponentConfigurationDTO configuration : scr.getComponentConfigurationDTOs(component)) {
                // SATISFIED: a delayed service that nobody has used yet
                if (configuration.state == ComponentConfigurationDTO.ACTIVE || configuration.state == ComponentConfigurationDTO.SATISFIED) {
                    result.remove(component.name);
                }
            }
        }
        return result;
    }
}
