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

import org.postgresql.ds.PGSimpleDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;

/** Waits until PostgreSQL accepts connections: in a container environment it often starts together with the application. */
final class DatabaseConnection {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnection.class);
    /** As on Karaf: with exponential backoff the wait grows by half each time. */
    private static final double BACKOFF = 1.5;
    private static final long LONGEST_WAIT = 60_000;
    /** Seconds. Without it a server that accepts the connection but stops answering would block the start for ever. */
    private static final int ANSWER_TIMEOUT = 10;

    private final PGSimpleDataSource database = new PGSimpleDataSource();
    private final String description;
    private final int attempts;
    private final long wait;
    private final boolean backoff;

    DatabaseConnection(final PlatformSettings settings) {
        this(settings, ANSWER_TIMEOUT);
    }

    DatabaseConnection(final PlatformSettings settings, final int answerTimeout) {
        database.setLoginTimeout(answerTimeout);
        database.setSocketTimeout(answerTimeout);
        database.setServerNames(new String[]{settings.text("rdbmsDbHost")});
        database.setPortNumbers(new int[]{settings.integer("rdbmsDbPort")});
        database.setDatabaseName(settings.text("rdbmsDbDatabase"));
        database.setUser(settings.text("rdbmsDbUser"));
        database.setPassword(settings.text("rdbmsDbPassword"));
        description = settings.text("rdbmsDbHost") + ":" + settings.integer("rdbmsDbPort") + "/" + settings.text("rdbmsDbDatabase") + " as " + settings.text("rdbmsDbUser");
        attempts = Math.max(1, settings.integer("databaseRetryMaxAttempts"));
        wait = settings.longInteger("databaseRetryWaitDuration");
        backoff = settings.flag("databaseRetryExponentialBackoff");
    }

    void await() throws InterruptedException {
        double duration = wait;
        for (int attempt = 1; ; attempt++) {
            try {
                database.getConnection().close();
                return;
            } catch (SQLException e) {
                if (attempt >= attempts) {
                    throw new IllegalStateException("No connection to the database " + description + " after " + attempt + " attempts", e);
                }
                log.warn("No connection to the database {} yet, attempt {} of {}: {}", description, attempt, attempts, e.getMessage());
            }
            Thread.sleep((long) duration);
            duration = backoff ? Math.min(duration * BACKOFF, LONGEST_WAIT) : duration;
        }
    }
}
