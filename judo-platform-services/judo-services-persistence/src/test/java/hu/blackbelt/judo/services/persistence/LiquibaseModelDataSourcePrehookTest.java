package hu.blackbelt.judo.services.persistence;

/*-
 * #%L
 * JUDO Services Persistence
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

import hu.blackbelt.judo.services.persistence.LiquibaseModelDataSourcePrehook.CheckOutcome;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletionException;

import static hu.blackbelt.judo.services.persistence.LiquibaseModelDataSourcePrehook.CHECK_COULD_NOT_RUN_MESSAGE;
import static hu.blackbelt.judo.services.persistence.LiquibaseModelDataSourcePrehook.NO_COMPATIBLE_SCHEMA_MESSAGE;
import static hu.blackbelt.judo.services.persistence.LiquibaseModelDataSourcePrehook.classifyCompletion;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * TP-31: pre-hook failure classifier (first match wins: any Error in the cause chain, otherwise ISE).
 */
class LiquibaseModelDataSourcePrehookTest {

    @Test
    void completionExceptionWrappingNoClassDefFoundErrorCouldNotRun() {
        assertEquals(CheckOutcome.CHECK_COULD_NOT_RUN,
                classifyCompletion(new CompletionException(new NoClassDefFoundError("org/eclipse/epsilon/etl/EtlModule"))));
    }

    @Test
    void noSuchMethodErrorCouldNotRun() {
        assertEquals(CheckOutcome.CHECK_COULD_NOT_RUN, classifyCompletion(new NoSuchMethodError("m")));
    }

    @Test
    void exceptionInInitializerErrorCouldNotRun() {
        assertEquals(CheckOutcome.CHECK_COULD_NOT_RUN, classifyCompletion(new ExceptionInInitializerError("init")));
    }

    @Test
    void illegalStateExceptionWithNoSuchFieldErrorCauseCouldNotRun() {
        assertEquals(CheckOutcome.CHECK_COULD_NOT_RUN,
                classifyCompletion(new IllegalStateException("wrapped", new NoSuchFieldError("f"))));
    }

    @Test
    void plainIllegalStateExceptionIsNoCompatibleSchema() {
        assertEquals(CheckOutcome.NO_COMPATIBLE_SCHEMA,
                classifyCompletion(new IllegalStateException("There are RDBMS model changes which have not been applied")));
    }

    @Test
    void completionExceptionWrappingIllegalStateExceptionIsNoCompatibleSchema() {
        assertEquals(CheckOutcome.NO_COMPATIBLE_SCHEMA,
                classifyCompletion(new CompletionException(new IllegalStateException("changes"))));
    }

    @Test
    void nullCauseIsReady() {
        assertEquals(CheckOutcome.READY, classifyCompletion(null));
    }

    @Test
    void errorOnlyDeepInChainWinsOverIllegalState() {
        assertEquals(CheckOutcome.CHECK_COULD_NOT_RUN,
                classifyCompletion(new IllegalStateException("outer",
                        new CompletionException(new IllegalStateException("inner", new LinkageError("deep"))))));
    }

    @Test
    void cyclicCauseChainTerminates() {
        IllegalStateException a = new IllegalStateException("a");
        IllegalStateException b = new IllegalStateException("b", a);
        a.initCause(b);
        assertEquals(CheckOutcome.NO_COMPATIBLE_SCHEMA, classifyCompletion(a));
    }

    @Test
    void messagesAreStable() {
        assertEquals("RDBMS schema compatibility check could not run", CHECK_COULD_NOT_RUN_MESSAGE);
        assertEquals("Could not find compatible schema model", NO_COMPATIBLE_SCHEMA_MESSAGE);
    }
}
