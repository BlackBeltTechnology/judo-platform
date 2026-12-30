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

import com.google.inject.AbstractModule;
import com.google.inject.Module;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.util.Modules;
import com.google.inject.util.Providers;
import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionProvider;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionRegistry;
import hu.blackbelt.judo.runtime.core.dispatcher.OperationCallInterceptor;
import hu.blackbelt.judo.runtime.core.dispatcher.OperationCallInterceptorProvider;
import hu.blackbelt.judo.runtime.core.security.keycloak.KeycloakRealmSynchronizer;
import org.eclipse.emf.ecore.EOperation;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ConnectException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** Runs the Northwind jars, the same as on Karaf, on an embedded database and without a Keycloak server. */
class NorthwindTest {

    private static final Predicate<URL> NORTHWIND = manifest -> manifest.toString().contains("northwind");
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
        final Map<String, String> all = new HashMap<>(Map.of("JUDO_PLATFORM_HTTP_PORT", "" + port));
        all.putAll(environment);
        return StandaloneApplication.start(PlatformSettingsTest.resolver(all), NorthwindTest.class.getClassLoader(), manifests,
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
