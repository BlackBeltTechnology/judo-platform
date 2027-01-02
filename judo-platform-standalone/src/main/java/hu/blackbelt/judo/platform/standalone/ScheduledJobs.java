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
import org.quartz.CronExpression;
import org.quartz.CronScheduleBuilder;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.impl.StdSchedulerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Runs the components of the application that are a {@link Runnable} with a schedule in their properties. The properties
 * are those of the Karaf scheduler, and it uses Quartz too, so a job runs at the same times.
 * <p>
 * Other than on Karaf: an invalid schedule stops the start instead of leaving the job out, and the jobs are in memory
 * only. Each instance of the application runs all of them.
 */
final class ScheduledJobs implements AutoCloseable {

    static final String EXPRESSION = "scheduler.expression";
    /** In seconds. */
    static final String PERIOD = "scheduler.period";
    static final String TIMES = "scheduler.times";
    static final String IMMEDIATE = "scheduler.immediate";
    static final String CONCURRENT = "scheduler.concurrent";

    private static final Logger log = LoggerFactory.getLogger(ScheduledJobs.class);

    private final Map<String, Runnable> jobs = new HashMap<>();
    private final long stopTimeout;
    private final Consumer<String> afterRun;
    /** Null if there are no jobs. */
    private final Scheduler scheduler;
    /** Names, one for each run. This and the following are guarded by the monitor of this object. */
    private final List<String> running = new ArrayList<>();
    private boolean paused;
    private long stopDeadline;

    /**
     * Checks the schedules. Nothing runs before {@link #start()}.
     *
     * @param components  those without a schedule are left out
     * @param stopTimeout seconds
     * @param afterRun    gets the name of the job, in its thread, also if the job failed
     */
    ScheduledJobs(final String modelName, final List<Provided<Runnable>> components, final int stopTimeout, final Consumer<String> afterRun) throws SchedulerException {
        this.afterRun = afterRun;
        this.stopTimeout = TimeUnit.SECONDS.toNanos(stopTimeout);
        // all schedules are checked before Quartz creates its threads
        final Map<JobDetail, Trigger> triggers = new LinkedHashMap<>();
        for (Provided<Runnable> component : components) {
            final Map<String, Object> properties = component.properties();
            if (properties.containsKey(EXPRESSION) || properties.containsKey(PERIOD)) {
                add(component.instance(), properties, triggers);
            }
        }
        scheduler = triggers.isEmpty() ? null : scheduler(modelName);
        for (Map.Entry<JobDetail, Trigger> job : triggers.entrySet()) {
            log.info("The job {} runs first at {}", job.getKey().getKey().getName(), scheduler.scheduleJob(job.getKey(), job.getValue()).toInstant());
        }
    }

    /** The settings are those of SingleInstanceSchedulerActivator, which each application has on Karaf. */
    private Scheduler scheduler(final String modelName) throws SchedulerException {
        final Properties settings = new Properties();
        settings.put(StdSchedulerFactory.PROP_SCHED_INSTANCE_NAME, modelName + "-jobs");
        settings.put("org.quartz.threadPool.class", "org.quartz.simpl.SimpleThreadPool");
        settings.put("org.quartz.threadPool.threadCount", "4");
        settings.put("org.quartz.jobStore.class", "org.quartz.simpl.RAMJobStore");
        final Scheduler quartz = new StdSchedulerFactory(settings).getScheduler();
        quartz.setJobFactory((fired, s) -> {
            final Runnable job = jobs.get(fired.getJobDetail().getKey().getName());
            return fired.getJobDetail().isConcurrentExecutionDisallowed() ? new SerialRun(job) : new Run(job);
        });
        return quartz;
    }

    private void add(final Runnable job, final Map<String, Object> properties, final Map<JobDetail, Trigger> triggers) {
        final String name = String.valueOf(properties.get("component.name"));
        final Trigger trigger;
        try {
            trigger = trigger(properties);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid schedule of the job " + name + ": " + e.getMessage(), e);
        }
        if (trigger.getFireTimeAfter(new Date(trigger.getStartTime().getTime() - 1)) == null) {
            log.warn("The job {} does not run: its schedule {} is in the past", name, properties.get(EXPRESSION));
            return;
        }
        jobs.put(name, job);
        triggers.put(JobBuilder.newJob(flag(properties, CONCURRENT, true) ? Run.class : SerialRun.class).withIdentity(name).build(), trigger);
    }

    private static Trigger trigger(final Map<String, Object> properties) {
        final Object expression = properties.get(EXPRESSION);
        if (expression != null) {
            try {
                return TriggerBuilder.newTrigger().withSchedule(CronScheduleBuilder.cronSchedule(new CronExpression(expression.toString()))).build();
            } catch (ParseException e) {
                throw new IllegalArgumentException(EXPRESSION + "=" + expression + " (" + e.getMessage() + ")", e);
            }
        }
        final long period = number(properties, PERIOD, 0);
        final long times = number(properties, TIMES, -1);
        if (period < 1 || times < -1) {
            throw new IllegalArgumentException(PERIOD + "=" + period + ", " + TIMES + "=" + times);
        }
        final SimpleScheduleBuilder schedule = SimpleScheduleBuilder.simpleSchedule().withIntervalInMilliseconds(TimeUnit.SECONDS.toMillis(period));
        // 0 is once, as on Karaf
        return TriggerBuilder.newTrigger()
                .startAt(new Date(System.currentTimeMillis() + (flag(properties, IMMEDIATE, false) ? 0 : TimeUnit.SECONDS.toMillis(period))))
                .withSchedule(times == -1 ? schedule.repeatForever() : schedule.withRepeatCount((int) Math.max(times - 1, 0))).build();
    }

    private static long number(final Map<String, Object> properties, final String name, final long otherwise) {
        final Object value = properties.get(name);
        try {
            return value == null ? otherwise : Long.parseLong(value.toString().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + "=" + value, e);
        }
    }

    private static boolean flag(final Map<String, Object> properties, final String name, final boolean otherwise) {
        final Object value = properties.get(name);
        return value == null ? otherwise : Boolean.parseBoolean(value.toString().trim());
    }

    void start() throws SchedulerException {
        if (scheduler != null) {
            scheduler.start();
        }
    }

    /** From now on no job begins. The time for the running ones begins too, so that the web server can stop meanwhile. */
    void pause() throws SchedulerException {
        synchronized (this) {
            if (paused) {
                return;
            }
            paused = true;
            stopDeadline = System.nanoTime() + stopTimeout;
        }
        if (scheduler != null) {
            scheduler.standby();
        }
    }

    /** Waits for the running jobs: they need the database. */
    @Override
    public void close() throws SchedulerException, InterruptedException {
        pause();
        synchronized (this) {
            long left = stopDeadline - System.nanoTime();
            while (!running.isEmpty() && left > 0) {
                TimeUnit.NANOSECONDS.timedWait(this, left);
                left = stopDeadline - System.nanoTime();
            }
            if (!running.isEmpty()) {
                log.warn("Jobs that did not end in time: {}", running);
            }
        }
        if (scheduler != null) {
            scheduler.shutdown(false);
        }
    }

    /** Quartz can still hand over a job when it is paused already. */
    private synchronized boolean begin(final String name) {
        return !paused && running.add(name);
    }

    private synchronized void end(final String name) {
        running.remove(name);
        notifyAll();
    }

    private class Run implements Job {

        private final Runnable job;

        Run(final Runnable job) {
            this.job = job;
        }

        @Override
        public void execute(final JobExecutionContext context) {
            final String name = context.getJobDetail().getKey().getName();
            if (begin(name)) {
                try {
                    job.run();
                } catch (Throwable e) {
                    // as on Karaf: the next run is not affected
                    log.error("The job {} failed", name, e);
                } finally {
                    try {
                        afterRun.accept(name);
                    } finally {
                        end(name);
                    }
                }
            }
        }
    }

    /** The next run waits for the end of this one. */
    @DisallowConcurrentExecution
    private final class SerialRun extends Run {

        SerialRun(final Runnable job) {
            super(job);
        }
    }
}
