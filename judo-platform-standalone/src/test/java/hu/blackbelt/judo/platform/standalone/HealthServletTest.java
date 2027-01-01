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

import hu.blackbelt.judo.platform.standalone.HealthCheck.Result;
import hu.blackbelt.judo.platform.standalone.HealthCheck.Status;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionProvider;
import hu.blackbelt.judo.runtime.core.security.OpenIdConfigurationProvider;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.Proxy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The expected answers are those of Karaf. */
class HealthServletTest {

    private final AtomicInteger pings = new AtomicInteger();
    private volatile Runnable keycloak = () -> { };
    private final HealthCheck health = new HealthCheck(stub(DispatcherFunctionProvider.class, List::of), false, stub(OpenIdConfigurationProvider.class, () -> {
        pings.incrementAndGet();
        keycloak.run();
        return null;
    }));
    private final Server server = new Server(0);

    private static <T> T stub(final Class<T> type, final java.util.function.Supplier<Object> answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, arguments) -> answer.get()));
    }

    @BeforeEach
    void start() throws Exception {
        final ServletContextHandler context = new ServletContextHandler();
        new HealthServlet(health, "shop").mount(context);
        server.setHandler(context);
        server.start();
    }

    @AfterEach
    void stop() throws Exception {
        server.stop();
        health.close();
    }

    private HttpResponse<String> get(final String path) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://localhost:" + ((ServerConnector) server.getConnectors()[0]).getLocalPort() + path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void answersAsKaraf() throws Exception {
        final HttpResponse<String> json = get("/system/health?tags=shop&format=json");
        assertEquals(200, json.statusCode());
        assertEquals("application/json;charset=utf-8", json.headers().firstValue("Content-Type").orElseThrow());
        assertEquals("OK", json.headers().firstValue("X-Health").orElseThrow());
        assertEquals("no-cache", json.headers().firstValue("Cache-Control").orElseThrow());
        final String check = "{\"name\":\"%s\",\"status\":\"OK\",\"timeInMs\":0,\"finishedAt\":\"T\",\"tags\":[\"shop\"],\"messages\":[{\"status\":\"OK\",\"message\":\"%s\"}]}";
        assertEquals("{\"overallResult\":\"OK\",\"results\":[" + String.join(",", check.formatted("ModelsCheck", "All models are active"),
                        check.formatted("OperationsCheck", "All operations are active"), check.formatted("PlatformComponentsCheck", "All platform components are active")) + "]}",
                json.body().replaceAll("\"timeInMs\":\\d+", "\"timeInMs\":0").replaceAll("\\d{4}-\\d\\d-\\d\\dT[\\d:.]{12}", "T"));
    }

    @ParameterizedTest
    @CsvSource({"/system/health.json, true", "/system/health/shop.json, true", "/system/health/shop?format=json, true", "/system/health?format=json&tags=a;shop, true",
            "/system/health/other.json, false", "/system/health?format=json&tags=other, false", "/system/health?format=json&tags=-shop, false", "/system/health?format=json&tags=-other, true"})
    void tagsSelectTheModel(final String path, final boolean selected) throws Exception {
        assertEquals(selected, get(path).body().contains("ModelsCheck"), path);
    }

    @Test
    void otherFormats() throws Exception {
        assertEquals("OK", get("/system/health.txt").body());
        assertTrue(get("/system/health").body().startsWith("<html>"));
        assertEquals("Invalid format <b> - supported formats: [html, json, txt]", get("/system/health?format=%3Cb%3E").body().trim());
        assertEquals("text/plain;charset=utf-8", get("/system/health?format=%3Cb%3E").headers().firstValue("Content-Type").orElseThrow());
    }

    @Test
    void withoutKeycloakItIsUnavailableAndTheAnswerHasNoStackTrace() throws Exception {
        keycloak = () -> {
            throw new IllegalStateException("http://internal:8080 is not available");
        };
        final HttpResponse<String> answer = get("/system/health.json");
        assertEquals(503, answer.statusCode());
        assertEquals("TEMPORARILY_UNAVAILABLE", answer.headers().firstValue("X-Health").orElseThrow());
        assertTrue(answer.body().contains("Missing platform components: [IdentityManager]"), answer.body());
        assertFalse(answer.body().contains("internal"), answer.body());
    }

    /** Questions do not add requests or threads while Keycloak hangs. */
    @Test
    void hangingKeycloakIsAWarning() throws Exception {
        final CountDownLatch end = new CountDownLatch(1);
        keycloak = () -> {
            try {
                end.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
        for (int i = 0; i < 3; i++) {
            final HttpResponse<String> answer = get("/system/health.json");
            assertEquals(200, answer.statusCode());
            assertTrue(answer.body().contains("Timeout: Check still running after"), answer.body());
            Thread.sleep(700);
        }
        Thread.sleep(1500);
        assertTrue(get("/system/health.txt").body().equals("WARN"));
        assertEquals(1, pings.get());
        end.countDown();
        Thread.sleep(2100);
        assertEquals("OK", get("/system/health.txt").body());
    }

    /** Karaf reports the end of a slow check at the next question too. */
    @Test
    void slowFailureIsReportedUntilASuccess() throws Exception {
        keycloak = () -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("slow failure");
        };
        assertEquals("WARN", get("/system/health.txt").body());
        Thread.sleep(2100);
        for (int i = 0; i < 3; i++) {
            assertEquals("TEMPORARILY_UNAVAILABLE", get("/system/health.txt").body());
            Thread.sleep(2100);
        }
        keycloak = () -> { };
        Thread.sleep(3000);
        get("/system/health.txt");
        Thread.sleep(2100);
        assertEquals("OK", get("/system/health.txt").body());
    }

    /** The setting is only for operations in Java. */
    @Test
    void missingOperations() {
        final EOperation operation = EcoreFactory.eINSTANCE.createEOperation();
        operation.setName("ship");
        final EClass order = EcoreFactory.eINSTANCE.createEClass();
        order.setName("Order");
        order.getEOperations().add(operation);
        final EPackage shop = EcoreFactory.eINSTANCE.createEPackage();
        shop.setName("shop");
        shop.getEClassifiers().add(order);

        assertEquals(Status.TEMPORARILY_UNAVAILABLE, operations(List.of(operation), List.of(), true).status());
        assertEquals(Status.WARN, operations(List.of(), List.of(operation), true).status());
        assertEquals(Status.TEMPORARILY_UNAVAILABLE, operations(List.of(), List.of(operation), false).status());
        assertEquals("Missing SDK operations: shop.Order#ship", operations(List.of(), List.of(operation), true).message());
    }

    private static Result operations(final List<EOperation> scripts, final List<EOperation> java, final boolean skipMissing) {
        final DispatcherFunctionProvider provider = DispatcherFunctionProvider.class.cast(Proxy.newProxyInstance(HealthServletTest.class.getClassLoader(),
                new Class<?>[]{DispatcherFunctionProvider.class}, (proxy, method, arguments) -> method.getName().equals("getMissingScripts") ? scripts : java));
        try (HealthCheck check = new HealthCheck(provider, skipMissing, stub(OpenIdConfigurationProvider.class, () -> null))) {
            return check.results().get(1);
        }
    }

    @Test
    void resultIsKeptForAMoment() throws Exception {
        for (int i = 0; i < 10; i++) {
            get("/system/health.txt");
        }
        assertEquals(1, pings.get());
    }
}
