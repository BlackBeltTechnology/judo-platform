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

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseConnectionTest {

    /** The driver itself limits only the first step, the question about encryption. This server answers it, and then nothing more. */
    @Test
    void aServerThatStopsAnsweringDoesNotBlockTheStart() throws Exception {
        try (ServerSocket server = new ServerSocket(0, 10, InetAddress.getLoopbackAddress())) {
            final AtomicInteger silent = new AtomicInteger();
            final Thread answers = new Thread(() -> {
                final List<Socket> open = new ArrayList<>();
                try {
                    while (true) {
                        final Socket socket = server.accept();
                        open.add(socket);
                        socket.getInputStream().readNBytes(8);
                        socket.getOutputStream().write('N');
                        silent.incrementAndGet();
                    }
                } catch (IOException e) {
                    // the end of the test closes the server
                }
            });
            answers.setDaemon(true);
            answers.start();
            final PlatformSettings settings = new PlatformSettings(PlatformSettingsTest.resolver(Map.of(
                    "JUDO_PLATFORM_RDBMS_DB_HOST", server.getInetAddress().getHostAddress(), "JUDO_PLATFORM_RDBMS_DB_PORT", "" + server.getLocalPort(),
                    "JUDO_PLATFORM_DATABASE_RETRY_MAX_ATTEMPTS", "2", "JUDO_PLATFORM_DATABASE_RETRY_WAIT_DURATION", "1")));
            final IllegalStateException e = assertTimeoutPreemptively(Duration.ofSeconds(30),
                    () -> assertThrows(IllegalStateException.class, () -> new DatabaseConnection(settings, 1).await()));
            assertEquals("after 2 attempts", e.getMessage().substring(e.getMessage().indexOf("after")));
            assertTrue(silent.get() >= 2, "attempts that got an answer: " + silent);
        }
    }
}
