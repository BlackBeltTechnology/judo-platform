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

import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionProvider;
import hu.blackbelt.judo.runtime.core.security.OpenIdConfigurationProvider;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import org.eclipse.emf.ecore.EOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The checks of Karaf. The port opens after everything has started, so only Keycloak can fail later.
 * <p>
 * Results are kept for two seconds and only one request is sent to Keycloak at a time: anybody can ask for the health,
 * and Keycloak must not get a request for each question.
 */
final class HealthCheck implements AutoCloseable {

    enum Status { OK, WARN, TEMPORARILY_UNAVAILABLE, CRITICAL }

    record Result(String name, Status status, String message, long milliseconds, LocalDateTime finished) {
    }

    private static final Logger log = LoggerFactory.getLogger(HealthCheck.class);

    /** The values of Karaf. */
    private static final Duration KEPT = Duration.ofSeconds(2);
    static final Duration TIMEOUT = Duration.ofSeconds(2);
    private static final Duration CRITICAL_AFTER = Duration.ofMinutes(5);

    private final Supplier<Result> operations;
    private final OpenIdConfigurationProvider keycloak;
    private final ExecutorService thread = Executors.newSingleThreadExecutor(task -> {
        final Thread worker = new Thread(task, "health check");
        worker.setDaemon(true);
        return worker;
    });
    private Future<?> ping;
    /** Of the last ping that ended, null if it was successful. */
    private Throwable lastFailure;
    private long pingBegin;
    private Status lastStatus = Status.OK;
    private List<Result> results;
    private long resultsAt;

    HealthCheck(final DispatcherFunctionProvider operations, final boolean skipMissingOperations, final OpenIdConfigurationProvider keycloak) {
        this.operations = () -> operations(operations, skipMissingOperations);
        this.keycloak = keycloak;
    }

    synchronized List<Result> results() {
        if (results == null || System.nanoTime() - resultsAt > KEPT.toNanos()) {
            results = List.of(new Result("ModelsCheck", Status.OK, "All models are active", 0, LocalDateTime.now()), operations.get(), platform());
            resultsAt = System.nanoTime();
        }
        return results;
    }

    static Status overall(final List<Result> results) {
        return results.stream().map(Result::status).max(Status::compareTo).orElse(Status.OK);
    }

    private static Result operations(final DispatcherFunctionProvider provider, final boolean skipMissing) {
        final String scripts = names(provider.getMissingScripts());
        final String java = names(provider.getMissingSdkOperations());
        final Status status;
        final String message;
        if (scripts.isEmpty() && java.isEmpty()) {
            status = Status.OK;
            message = "All operations are active";
        } else {
            // as on Karaf, the setting is only for operations in Java
            status = skipMissing && !java.isEmpty() ? Status.WARN : Status.TEMPORARILY_UNAVAILABLE;
            message = (scripts.isEmpty() ? "" : "Missing scripts: " + scripts + "; ") + "Missing SDK operations: " + java;
        }
        return new Result("OperationsCheck", status, message, 0, LocalDateTime.now());
    }

    private static String names(final List<EOperation> operations) {
        return operations.stream().map(AsmUtils::getOperationFQName).sorted().collect(Collectors.joining(","));
    }

    /** The result has no stack trace, unlike on Karaf: it is public, and the log has it. */
    private Result platform() {
        if (ping != null && ping.isDone()) {
            // it can have ended after the timeout
            endOfPing(Duration.ZERO);
            ping = null;
        }
        if (ping == null) {
            pingBegin = System.nanoTime();
            ping = thread.submit(keycloak::ping);
        }
        final boolean ended = endOfPing(TIMEOUT);
        final Duration running = Duration.ofNanos(System.nanoTime() - pingBegin);
        final Status status;
        final String message;
        if (!ended && running.compareTo(CRITICAL_AFTER) > 0) {
            status = Status.CRITICAL;
            message = timeout(running);
        } else if (lastFailure != null) {
            status = Status.TEMPORARILY_UNAVAILABLE;
            message = "Missing platform components: [IdentityManager]";
        } else if (!ended) {
            status = Status.WARN;
            message = timeout(running);
        } else {
            status = Status.OK;
            message = "All platform components are active";
        }
        if (status != lastStatus) {
            if (status == Status.OK) {
                log.info("Health: {}", message);
            } else {
                log.warn("Health: {}", message, lastFailure);
            }
            lastStatus = status;
        }
        return new Result("PlatformComponentsCheck", status, message, running.toMillis(), LocalDateTime.now());
    }

    private static String timeout(final Duration running) {
        return String.format(Locale.ROOT, "Timeout: Check still running after %.1fsec", running.toMillis() / 1000.0);
    }

    /** @return false if the ping still runs */
    private boolean endOfPing(final Duration timeout) {
        try {
            ping.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            lastFailure = null;
        } catch (TimeoutException e) {
            return false;
        } catch (ExecutionException e) {
            lastFailure = e.getCause();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        return true;
    }

    @Override
    public void close() {
        thread.shutdownNow();
    }
}
