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

import com.sun.net.httpserver.HttpServer;
import com.google.inject.AbstractModule;
import com.google.inject.Module;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.util.Modules;
import com.google.inject.util.Providers;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import hu.blackbelt.email.api.EmailService;
import hu.blackbelt.osgi.i18n.api.I18nService;
import hu.blackbelt.osgi.filestore.api.FileStoreService;
import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.component.ApplicationComponent;
import hu.blackbelt.judo.runtime.core.component.ComponentModule;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionProvider;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionRegistry;
import hu.blackbelt.judo.runtime.core.dispatcher.Export;
import hu.blackbelt.judo.runtime.core.dispatcher.OperationCallInterceptor;
import hu.blackbelt.judo.runtime.core.dispatcher.OperationCallInterceptorProvider;
import hu.blackbelt.judo.runtime.core.dispatcher.UnsupportedExportImpl;
import hu.blackbelt.judo.runtime.core.guice.JudoModelLoader;
import hu.blackbelt.judo.runtime.core.security.keycloak.KeycloakRealmSynchronizer;
import hu.blackbelt.judo.services.security.osgi.IdentityManagerReady;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.eclipse.emf.ecore.EOperation;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.ops4j.pax.web.service.http.HttpService;
import org.ops4j.pax.web.service.http.NamespaceException;
import org.osgi.service.cm.ConfigurationAdmin;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import javax.transaction.NotSupportedException;
import javax.transaction.RollbackException;
import javax.transaction.Status;
import javax.transaction.UserTransaction;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Collection;
import java.util.Dictionary;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** Runs the Northwind jars, the same as on Karaf, on an embedded database and without a Keycloak server. */
class NorthwindTest {

    private static final Predicate<URL> NORTHWIND = manifest -> manifest.toString().contains("northwind");
    @TempDir
    private Path directory;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void startsAnswersAndStops() throws Exception {
        final int port = freePort();
        try (StandaloneApplication application = start(port, Map.of())) {
            final HttpResponse<String> response = post(port, "/api/northwind/ExternalUser/ExternalUser/allCategories/~list", "{}");
            assertEquals(200, response.statusCode(), response.body());
        }
        assertThrows(UncheckedIOException.class, () -> post(port, "/", "{}"));
    }

    @Test
    void healthDependsOnKeycloakAndTheIndexPageIsThere() throws Exception {
        final int port = freePort();
        final HttpServer keycloak = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        keycloak.createContext("/", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        keycloak.start();
        try (StandaloneApplication application = start(port, Map.of("JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL", "http://localhost:" + keycloak.getAddress().getPort() + "/auth"))) {
            assertEquals(200, get(port, "/system/health?tags=northwind").statusCode());
            assertEquals("[]", get(port, "/apps/application_list.json").body());
            keycloak.stop(0);
            Thread.sleep(2100);
            assertEquals(503, get(port, "/system/health?tags=northwind").statusCode());
        } finally {
            keycloak.stop(0);
        }
        try (StandaloneApplication application = start(port, Map.of("JUDO_PLATFORM_WEB_APPLICATION_INDEX", "false"))) {
            assertEquals(404, get(port, "/apps/index.html").statusCode());
        }
    }

    private HttpResponse<String> get(final int port, final String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    /** The token of an attribute, upload, download with the token of the answer. */
    @ParameterizedTest
    @ValueSource(strings = {"filesystem", "rdbms"})
    void uploadsAndDownloadsFiles(final String type) throws Exception {
        final int port = freePort();
        final byte[] photo = {(byte) 0xff, (byte) 0xd8, 1, 2, 3};
        try (StandaloneApplication application = start(port, Map.of("JUDO_PLATFORM_FILESTORE", type, "JUDO_PLATFORM_FILESTORE_DIRECTORY", directory.toString()))) {
            final HttpResponse<String> uploadToken = post(port, "/api/northwind/ExternalUser/services/ProductInfo/photo/~upload-token", "");
            assertEquals(200, uploadToken.statusCode(), uploadToken.body());

            final HttpRequest.Builder upload = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/northwind/upload"))
                    .header("Content-Type", "multipart/form-data; boundary=limit").POST(HttpRequest.BodyPublishers.concat(
                            HttpRequest.BodyPublishers.ofString("--limit\r\nContent-Disposition: form-data; name=\"photo\"; filename=\"a.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n"),
                            HttpRequest.BodyPublishers.ofByteArray(photo), HttpRequest.BodyPublishers.ofString("\r\n--limit--\r\n")));
            assertEquals(403, client.send(upload.build(), HttpResponse.BodyHandlers.ofString()).statusCode(), "without a token");
            final HttpResponse<String> uploaded = client.send(upload.header("X-Token", token(uploadToken.body())).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, uploaded.statusCode(), uploaded.body());

            final HttpResponse<byte[]> downloaded = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/northwind/download"))
                    .header("X-Token", token(uploaded.body())).build(), HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, downloaded.statusCode());
            assertArrayEquals(photo, downloaded.body());
            // components of the application can use the store too
            assertNotNull(application.getInstance(FileStoreService.class));
        }
    }

    private static String token(final String json) {
        final Matcher token = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        assertTrue(token.find(), json);
        return token.group(1);
    }

    /** The only exported list of Northwind needs a login, so this does not use the REST API. */
    @Test
    void exportsToExcelInTheTimeZoneOfThePlatform() throws Exception {
        final String type = "northwind.services.InternationalOrderInfo";
        final List<Payload> orders = List.of(Payload.map("orderDate", LocalDateTime.of(2026, 7, 1, 22, 30), "exciseTax", 12.5, "shipperName", "Ödön Őri"));
        final List<String> attributes = List.of("orderDate", "exciseTax", "shipperName");
        try (StandaloneApplication application = start(freePort(), Map.of("JUDO_PLATFORM_DEFAULT_ZONE_ID", "Asia/Tokyo"));
             InputStream excel = application.getInstance(Export.class).exportToInputStream(null, orders, attributes, null, application.getInstance(JudoModelLoader.class).getAsmModel(), type, Locale.ROOT);
             Workbook workbook = WorkbookFactory.create(excel)) {
            final Map<String, Cell> row = new HashMap<>();
            workbook.getSheetAt(0).getRow(0).forEach(title -> row.put(title.getStringCellValue(), workbook.getSheetAt(0).getRow(1).getCell(title.getColumnIndex())));
            assertEquals("InternationalOrderInfo", workbook.getSheetName(0));
            assertEquals(LocalDateTime.of(2026, 7, 2, 7, 30), row.get("orderDate").getLocalDateTimeCellValue());
            assertEquals(12.5, row.get("exciseTax").getNumericCellValue());
            assertEquals("Ödön Őri", row.get("shipperName").getStringCellValue());
        }
        try (StandaloneApplication application = start(freePort(), Map.of("JUDO_PLATFORM_DEFAULT_EXPORTER", "none"))) {
            assertInstanceOf(UnsupportedExportImpl.class, application.getInstance(Export.class));
        }
    }

    @Test
    void unknownTypeOfTheFileStoreIsAnError() {
        final IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> start(freePort(), Map.of("JUDO_PLATFORM_FILESTORE", "database")));
        assertEquals("JUDO_PLATFORM_FILESTORE=database (supported: filesystem, rdbms, s3)", e.getMessage());
    }

    /** A request that runs when the stop begins gets its answer, a later one is refused. */
    @Test
    void runningRequestFinishesBeforeTheStop() throws Exception {
        final int port = freePort();
        final CountDownLatch running = new CountDownLatch(1);
        final CountDownLatch stopping = new CountDownLatch(1);
        final OperationCallInterceptor slow = new OperationCallInterceptor() {
            @Override
            public String getName() {
                return "slow";
            }

            @Override
            public Collection<EOperation> getOperations(final AsmModel model) {
                return new AsmUtils(model.getResourceSet()).all(EOperation.class).filter(o -> AsmUtils.getOperationFQName(o).endsWith("ExternalUser#_listAllCategories")).toList();
            }

            @Override
            public Object preCall(final EOperation operation, final Object payload) {
                running.countDown();
                try {
                    stopping.await(20, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
                return payload;
            }

            @Override
            public Object postCall(final EOperation operation, final Object payload, final Object result) {
                return result;
            }
        };
        try (StandaloneApplication application = start(port, Map.of())) {
            application.getInstance(OperationCallInterceptorProvider.class).getCallOperationInterceptors().add(slow);

            final CompletableFuture<HttpResponse<String>> request = CompletableFuture.supplyAsync(() -> post(port, "/api/northwind/ExternalUser/ExternalUser/allCategories/~list", "{}"));
            assertTrue(running.await(10, TimeUnit.SECONDS), "the interceptor was not called");
            final CompletableFuture<Void> stop = CompletableFuture.runAsync(application::close);
            waitUntilRefused(port);
            assertFalse(stop.isDone(), "the stop did not wait for the request");
            assertFalse(request.isDone(), "the request ended before its operation");
            stopping.countDown();

            assertEquals(200, request.get(20, TimeUnit.SECONDS).statusCode());
            stop.get(20, TimeUnit.SECONDS);
            assertThrows(UncheckedIOException.class, () -> post(port, "/", "{}"));
        } finally {
            stopping.countDown();
        }
    }

    /** A component as the annotation processor generates it, from a jar of the application. */
    @Test
    void runsTheJobsOfTheApplicationWhenItIsReady() throws Exception {
        JobModule.ANSWERS.clear();
        try (URLClassLoader loader = application(JobModule.class)) {
            start(freePort(), Map.of(), Map.of(), loader, NORTHWIND, UnaryOperator.identity()).close();

            final int port = freePort();
            JobModule.request = () -> get(port, "/system/health").statusCode();
            try (StandaloneApplication application = start(port, Map.of(), Map.of("job", Map.of("scheduler.expression", "* * * * * ?")), loader, NORTHWIND, UnaryOperator.identity())) {
                final Integer first = JobModule.ANSWERS.poll(10, TimeUnit.SECONDS);
                assertNotNull(first, "the job did not run");
                assertTrue(first > 0, "the first run was without the web server or the database");
                // the web server stops before the running jobs end, the database after them
                JobModule.request = () -> 1;
            }
            assertTrue(JobModule.ANSWERS.stream().allMatch(answer -> answer > 0), "the job ran without the database");
            JobModule.ANSWERS.clear();
            assertNull(JobModule.ANSWERS.poll(1500, TimeUnit.MILLISECONDS), "the job ran after the stop");
        }
    }

    /** A jar that contains only the name of a generated module. */
    private URLClassLoader application(final Class<?> module) throws IOException {
        final Path jar = directory.resolve("northwind-" + module.getSimpleName() + ".jar");
        final Manifest manifest = new Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        manifest.getMainAttributes().putValue("Judo-Guice-Modules", module.getName());
        new JarOutputStream(Files.newOutputStream(jar), manifest).close();
        return new URLClassLoader(new URL[]{jar.toUri().toURL()}, NorthwindTest.class.getClassLoader());
    }

    /** As in ParkHere: one component registers the messages, another one uses them for an email. */
    @Test
    void sendsEmailsWithTheMessagesOfTheApplication() throws Exception {
        final GreenMail server = new GreenMail(new ServerSetup(0, "localhost", ServerSetup.PROTOCOL_SMTP));
        server.start();
        server.setUser("shop@test.hu", "shop", "secret");
        final Map<String, String> environment = new HashMap<>(Map.of("JUDO_PLATFORM_MAIL_SMTP_HOST", "localhost", "JUDO_PLATFORM_MAIL_SMTP_PORT", "" + server.getSmtp().getPort(),
                "JUDO_PLATFORM_MAIL_SMTP_USER", "shop", "JUDO_PLATFORM_MAIL_SMTP_PASSWORD", "secret", "JUDO_PLATFORM_MAIL_SMTP_AUTH", "true"));
        try (URLClassLoader loader = application(EmailModule.class)) {
            start(freePort(), environment, Map.of(), loader, NORTHWIND, UnaryOperator.identity()).close();
            assertEquals(1, server.getReceivedMessages().length);
            assertEquals("Megrendelés: US$100 köszönjük", server.getReceivedMessages()[0].getSubject());
            assertEquals("Kedves Ödön!", server.getReceivedMessages()[0].getContent().toString().trim());

            // the default of Karaf: to the log
            start(freePort(), Map.of(), Map.of(), loader, NORTHWIND, UnaryOperator.identity()).close();
            assertEquals(1, server.getReceivedMessages().length);

            final IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> start(freePort(), Map.of("JUDO_PLATFORM_LOG_SMTP_SERVER", "false"), Map.of(), loader, NORTHWIND, UnaryOperator.identity()));
            assertEquals("Components with missing services: 1\n  mailer needs " + EmailService.class.getName(), e.getMessage());
        } finally {
            server.stop();
        }
    }

    /** NorthwindTest$Messages_hu.properties */
    public interface Messages {

        String ordered(String price);
    }

    public static final class EmailModule extends ComponentModule {

        @Override
        protected List<ApplicationComponent<?>> components() {
            return List.of(new ApplicationComponent<Runnable>("mailer") {
                private EmailService email;
                private Messages messages;

                {
                    uses(EmailService.class, null);
                    uses(Messages.class, null);
                }

                @Override
                protected void connect(final Runnable component, final Services services) {
                    email = services.get(EmailService.class);
                    messages = services.get(Messages.class);
                }

                @Override
                protected Runnable create() {
                    return () -> email.sendMessage(EmailService.EmailMessage.emailBuilder().from("shop@test.hu").to("a@test.hu")
                            .subject(messages.ordered("US$100")).plaintTemplate("Kedves {{name}}!").model(Map.of("name", "Ödön")));
                }

                @Override
                protected void activate(final Runnable component) {
                    component.run();
                }
            }, new ApplicationComponent<Object>("messages") {
                private I18nService i18n;

                {
                    registers(Messages.class);
                    uses(I18nService.class, null);
                }

                @Override
                protected Object create() {
                    return new Object();
                }

                @Override
                protected void connect(final Object component, final Services services) {
                    i18n = services.get(I18nService.class);
                }

                @Override
                protected void activate(final Object component) {
                    i18n.register(Messages.class, () -> new Locale("hu"));
                }

                @Override
                protected void deactivate(final Object component) {
                    i18n.unregister(Messages.class);
                }
            });
        }
    }

    /** As in RackInspect: a servlet of its own, a configuration that is read by its name, transactions in a job. */
    @Test
    void providesServicesOfKaraf() throws Exception {
        final int port = freePort();
        try (URLClassLoader loader = application(KarafModule.class);
             StandaloneApplication application = start(port, Map.of(), Map.of("photos", Map.of("path", "/photos")), loader, NORTHWIND, UnaryOperator.identity())) {
            assertEquals("photo-servlet /1/2", get(port, "/photos/1/2").body());
            assertEquals(404, get(port, "/photo").statusCode());
            assertEquals(200, post(port, "/api/northwind/ExternalUser/ExternalUser/allCategories/~list", "{}").statusCode());

            final DataSource database = application.getInstance(DataSource.class);
            final JdbcTemplate sql = new JdbcTemplate(database);
            sql.execute("CREATE TABLE T_SHOT (ID INTEGER)");
            final UserTransaction transaction = application.getInstance(UserTransaction.class);
            assertEquals(Status.STATUS_NO_TRANSACTION, transaction.getStatus());
            assertThrows(IllegalStateException.class, transaction::commit);

            transaction.begin();
            assertEquals(Status.STATUS_ACTIVE, transaction.getStatus());
            assertThrows(NotSupportedException.class, transaction::begin);
            sql.update("INSERT INTO T_SHOT VALUES (1)");
            transaction.rollback();
            assertEquals(0, sql.queryForObject("SELECT COUNT(*) FROM T_SHOT", Integer.class));

            transaction.begin();
            sql.update("INSERT INTO T_SHOT VALUES (2)");
            transaction.commit();
            assertEquals(1, sql.queryForObject("SELECT COUNT(*) FROM T_SHOT", Integer.class));

            transaction.begin();
            sql.update("INSERT INTO T_SHOT VALUES (3)");
            transaction.setRollbackOnly();
            assertEquals(Status.STATUS_MARKED_ROLLBACK, transaction.getStatus());
            assertThrows(RollbackException.class, transaction::commit);
            assertEquals(Status.STATUS_NO_TRANSACTION, transaction.getStatus());

            // a job that ends with an Error
            transaction.begin();
            sql.update("INSERT INTO T_SHOT VALUES (4)");
            application.getInstance(SpringUserTransaction.class).rollbackAfter("photos");
            assertEquals(Status.STATUS_NO_TRANSACTION, transaction.getStatus());
            assertEquals(1, sql.queryForObject("SELECT COUNT(*) FROM T_SHOT", Integer.class));
        }
    }

    public static final class KarafModule extends ComponentModule {

        @Override
        protected List<ApplicationComponent<?>> components() {
            return List.of(new ApplicationComponent<HttpServlet>("photos") {
                private HttpService http;
                private ConfigurationAdmin configurations;

                {
                    uses(HttpService.class, null);
                    uses(ConfigurationAdmin.class, null);
                    uses(IdentityManagerReady.class, null);
                }

                @Override
                protected HttpServlet create() {
                    return new HttpServlet() {
                        @Override
                        protected void doGet(final HttpServletRequest request, final HttpServletResponse response) throws IOException {
                            response.getWriter().print(getInitParameter("servlet-name") + " " + request.getPathInfo());
                        }
                    };
                }

                @Override
                protected void connect(final HttpServlet component, final Services services) {
                    http = services.get(HttpService.class);
                    configurations = services.get(ConfigurationAdmin.class);
                }

                @Override
                protected void activate(final HttpServlet component) throws Exception {
                    assertNull(configurations.getConfiguration("unknown", null).getProperties());
                    final Dictionary<String, Object> photos = configurations.getConfiguration("photos").getProperties();
                    assertEquals("photos", photos.get("service.pid"));
                    assertThrows(UnsupportedOperationException.class, () -> configurations.getConfiguration("photos").update());
                    assertThrows(UnsupportedOperationException.class, () -> http.registerResources("/files", "/", null));
                    final String path = (String) photos.get("path");
                    http.registerServlet(path, component, new Hashtable<>(Map.of("servlet-name", "photo-servlet")), null);
                    assertThrows(NamespaceException.class, () -> http.registerServlet(path, component, null, null));
                }

                @Override
                protected void deactivate(final HttpServlet component) {
                    http.unregister("/photos");
                }
            });
        }
    }

    /** The job calls the application and uses a service of the platform. */
    public static final class JobModule extends ComponentModule {

        static final BlockingQueue<Integer> ANSWERS = new LinkedBlockingQueue<>();
        static volatile Callable<Integer> request;

        @Override
        protected List<ApplicationComponent<?>> components() {
            return List.of(new ApplicationComponent<Runnable>("job") {
                private DataSource database;

                {
                    configuration("job", true);
                    provides(Runnable.class);
                    uses(DataSource.class, null);
                }

                @Override
                protected void connect(final Runnable component, final Services services) {
                    database = services.get(DataSource.class);
                }

                @Override
                protected Runnable create() {
                    return () -> {
                        try (Connection connection = database.getConnection()) {
                            ANSWERS.add(connection.isValid(1) ? request.call() : -1);
                        } catch (Exception e) {
                            ANSWERS.add(-1);
                        }
                    };
                }
            });
        }
    }

    /** The web server closes its port first when it stops. */
    private static void waitUntilRefused(final int port) throws Exception {
        for (int i = 0; i < 200; i++) {
            try (Socket socket = new Socket("localhost", port)) {
                Thread.sleep(50);
            } catch (ConnectException e) {
                return;
            }
        }
        fail("the stop did not begin");
    }

    @Test
    void occupiedPortIsNamedAndNothingKeepsRunning() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            final IllegalStateException e = assertThrows(IllegalStateException.class, () -> start(socket.getLocalPort(), Map.of()));
            assertEquals("Unable to start the web server on port " + socket.getLocalPort(), e.getMessage());
        }
        assertTrue(Thread.getAllStackTraces().keySet().stream().noneMatch(thread -> thread.getName().startsWith("qtp")), "threads of the web server");
    }

    @Test
    void missingImplementationIsNamedByTheOperation() throws Exception {
        final UnaryOperator<Module> withoutShip = platform -> Modules.override(platform).with(new AbstractModule() {
            @Provides
            @Singleton
            DispatcherFunctionProvider operations(final AsmModel model) {
                return new DispatcherFunctionRegistry(model) {
                    @Override
                    public void register(final String operation, final Function<Payload, Payload> function, final boolean script) {
                        if (!operation.equals("northwind.entities.Order#ship")) {
                            super.register(operation, function, script);
                        }
                    }
                };
            }
        });

        final IllegalStateException e = assertThrows(IllegalStateException.class, () -> start(freePort(), Map.of(), withoutShip));
        assertEquals("Operations of the model without an implementation: northwind.entities.Order#ship", e.getMessage());

        start(freePort(), Map.of("JUDO_PLATFORM_SKIP_MISSING_SDK_OPERATIONS_CHECK", "true"), withoutShip).close();
    }

    /** The model contains a script for the operation, the class in the app jar only replaces it. */
    @Test
    void scriptIsUsedIfTheJavaImplementationIsMissing() throws Exception {
        final Predicate<URL> withoutApp = NORTHWIND.and(manifest -> !manifest.toString().contains("northwind-esm-app"));
        try (StandaloneApplication application = start(freePort(), Map.of(), withoutApp, UnaryOperator.identity())) {
            final DispatcherFunctionProvider operations = application.getInstance(DispatcherFunctionProvider.class);
            assertTrue(operations.getSdkFunctions().isEmpty());
            assertTrue(operations.getScriptFunctions().keySet().stream().anyMatch(o -> AsmUtils.getOperationFQName(o).equals("northwind.entities.Order#changeShipment")));
        }
    }

    @Test
    void anotherModelInTheSettingsIsAnError() {
        final IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> start(freePort(), Map.of("JUDO_PLATFORM_TARGET_DATASOURCE_MODEL_NAME", "other")));
        assertEquals("JUDO_PLATFORM_TARGET_DATASOURCE_MODEL_NAME=other is not the model of the application: northwind", e.getMessage());
    }

    private static StandaloneApplication start(final int port, final Map<String, String> environment) {
        return start(port, environment, UnaryOperator.identity());
    }

    private static StandaloneApplication start(final int port, final Map<String, String> environment, final UnaryOperator<Module> adaptation) {
        return start(port, environment, NORTHWIND, adaptation);
    }

    private static StandaloneApplication start(final int port, final Map<String, String> environment, final Predicate<URL> manifests,
                                               final UnaryOperator<Module> adaptation) {
        return start(port, environment, Map.of(), NorthwindTest.class.getClassLoader(), manifests, adaptation);
    }

    private static StandaloneApplication start(final int port, final Map<String, String> environment, final Map<String, Map<String, Object>> configurations,
                                               final ClassLoader loader, final Predicate<URL> manifests, final UnaryOperator<Module> adaptation) {
        final Map<String, String> all = new HashMap<>(Map.of("JUDO_PLATFORM_HTTP_PORT", "" + port));
        all.putAll(environment);
        return StandaloneApplication.start(PlatformSettingsTest.resolver(all), configurations, loader, manifests,
                platform -> Modules.override(adaptation.apply(platform)).with(binder -> binder.bind(KeycloakRealmSynchronizer.class).toProvider(Providers.of(null))));
    }

    private HttpResponse<String> post(final int port, final String path, final String body) {
        try {
            return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
