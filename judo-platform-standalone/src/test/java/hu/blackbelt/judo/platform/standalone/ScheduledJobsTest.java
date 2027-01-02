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

import hu.blackbelt.judo.runtime.core.component.ApplicationModule.Provided;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.quartz.impl.SchedulerRepository;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduledJobsTest {

    private static final String EVERY_SECOND = "* * * * * ?";

    @Test
    void runsAfterTheStartAndAgainAfterAFailure() throws Exception {
        final CountDownLatch runs = new CountDownLatch(2);
        try (ScheduledJobs jobs = jobs(10, job(() -> {
            runs.countDown();
            throw new NoClassDefFoundError("test");
        }, "scheduler.expression", EVERY_SECOND))) {
            Thread.sleep(1500);
            assertEquals(2, runs.getCount(), "it ran before the start");
            jobs.start();
            assertTrue(runs.await(5, TimeUnit.SECONDS));
        }
    }

    @ParameterizedTest
    @CsvSource({"false, 1", "true, 2"})
    void overlapsOnlyIfAllowed(final String concurrent, final int expected) throws Exception {
        final AtomicInteger running = new AtomicInteger();
        final AtomicInteger most = new AtomicInteger();
        final CountDownLatch begun = new CountDownLatch(expected);
        final CountDownLatch end = new CountDownLatch(1);
        try (ScheduledJobs jobs = jobs(10, job(() -> {
            most.accumulateAndGet(running.incrementAndGet(), Math::max);
            begun.countDown();
            await(end);
            running.decrementAndGet();
        }, "scheduler.expression", EVERY_SECOND, "scheduler.concurrent", concurrent))) {
            jobs.start();
            try {
                assertTrue(begun.await(10, TimeUnit.SECONDS));
                Thread.sleep(2500);
                assertEquals(expected, Math.min(most.get(), 2));
            } finally {
                end.countDown();
            }
        }
    }

    @Test
    void periodAndNumberOfRuns() throws Exception {
        final AtomicInteger once = new AtomicInteger();
        final AtomicInteger twice = new AtomicInteger();
        final CountDownLatch second = new CountDownLatch(2);
        final AtomicInteger later = new AtomicInteger();
        try (ScheduledJobs jobs = jobs(10,
                job(once::incrementAndGet, "scheduler.period", "1", "scheduler.times", "1", "scheduler.immediate", "true"),
                job(() -> {
                    twice.incrementAndGet();
                    second.countDown();
                }, "scheduler.period", 1L, "scheduler.times", 2, "scheduler.immediate", true),
                job(later::incrementAndGet, "scheduler.period", "60"))) {
            jobs.start();
            assertTrue(second.await(10, TimeUnit.SECONDS));
            Thread.sleep(1500);
        }
        assertEquals(List.of(1, 2, 0), List.of(once.get(), twice.get(), later.get()));
    }

    @Test
    void stopWaitsForTheRunningJobAndBeginsNoOther() throws Exception {
        final AtomicInteger begun = new AtomicInteger();
        final CountDownLatch running = new CountDownLatch(1);
        final CountDownLatch end = new CountDownLatch(1);
        final ScheduledJobs jobs = jobs(20, job(() -> {
            begun.incrementAndGet();
            running.countDown();
            await(end);
        }, "scheduler.expression", EVERY_SECOND, "scheduler.concurrent", "false"));
        jobs.start();
        assertTrue(running.await(5, TimeUnit.SECONDS));
        final CountDownLatch stopping = new CountDownLatch(1);
        final CompletableFuture<Void> stop = CompletableFuture.runAsync(() -> {
            stopping.countDown();
            close(jobs);
        });
        await(stopping);
        Thread.sleep(1500);
        assertFalse(stop.isDone(), "the stop did not wait for the job");
        end.countDown();
        stop.get(5, TimeUnit.SECONDS);
        Thread.sleep(1500);
        assertEquals(1, begun.get());
    }

    /** The time of the web server counts too, so both together do not take longer. */
    @Test
    void stopDoesNotWaitForever() throws Exception {
        final CountDownLatch running = new CountDownLatch(1);
        final CountDownLatch end = new CountDownLatch(1);
        final ScheduledJobs jobs = jobs(2, job(() -> {
            running.countDown();
            await(end);
        }, "scheduler.expression", EVERY_SECOND));
        jobs.start();
        assertTrue(running.await(5, TimeUnit.SECONDS));
        jobs.pause();
        Thread.sleep(2000);
        assertTimeout(Duration.ofSeconds(1), jobs::close);
        end.countDown();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "scheduler.expression | 0 0/5 * * *    | scheduler.expression=0 0/5 * * * (",
            "scheduler.expression | ''             | scheduler.expression= (",
            "scheduler.period     | 0              | scheduler.period=0, scheduler.times=-1",
            "scheduler.period     | 5m             | scheduler.period=5m"})
    void invalidScheduleStopsTheStart(final String property, final String value, final String message) {
        final IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> jobs(10, job(() -> { }, "scheduler.expression", EVERY_SECOND), job(() -> { }, property, value)));
        assertTrue(e.getMessage().startsWith("Invalid schedule of the job job1: " + message), e.getMessage());
        assertNull(SchedulerRepository.getInstance().lookup("test-jobs"), "the scheduler still runs");
    }

    /** A job for one date must not prevent a start after that date. */
    @Test
    void leavesOutWhatHasNoScheduleOrIsInThePast() throws Exception {
        final AtomicInteger runs = new AtomicInteger();
        try (ScheduledJobs jobs = jobs(10, job(runs::incrementAndGet), job(runs::incrementAndGet, "scheduler.expression", "0 0 0 1 1 ? 2020"))) {
            jobs.start();
            Thread.sleep(1200);
        }
        assertEquals(0, runs.get());
    }

    private record Definition(Runnable job, Map<String, Object> properties) {
    }

    private static Definition job(final Runnable job, final Object... properties) {
        final Map<String, Object> all = new HashMap<>();
        for (int i = 0; i < properties.length; i += 2) {
            all.put((String) properties[i], properties[i + 1]);
        }
        return new Definition(job, all);
    }

    private static ScheduledJobs jobs(final int stopTimeout, final Definition... definitions) throws Exception {
        final List<Provided<Runnable>> components = new ArrayList<>();
        for (Definition definition : definitions) {
            definition.properties().put("component.name", "job" + components.size());
            components.add(new Provided<>(definition.job(), definition.properties()));
        }
        return new ScheduledJobs("test", components, stopTimeout, name -> { });
    }

    private static void await(final CountDownLatch latch) {
        try {
            latch.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void close(final ScheduledJobs jobs) {
        try {
            jobs.close();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
