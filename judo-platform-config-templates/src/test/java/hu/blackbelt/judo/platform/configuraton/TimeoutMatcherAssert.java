package hu.blackbelt.judo.platform.configuraton;

/*-
 * #%L
 * JUDO platform configuration templates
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

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.StringDescription;

import java.util.concurrent.Callable;

public class TimeoutMatcherAssert {
    public static <T> void assertThatWithinSeconds(Callable<T> condition, int timeoutInSecs, Matcher<? super T> matcher) throws Exception {
        assertThatWithinSeconds("", condition, timeoutInSecs, matcher);
    }

    public static <T> void assertThatWithinSeconds(String reason, Callable<T> condition, int timeoutInSecs, Matcher<? super T> matcher) throws Exception {
        if (!Satisfied.inTime(() -> matcher.matches(condition.call()), timeoutInSecs)) {
            Description description = new StringDescription();
            description.appendText(reason)
                    .appendText("\nExpected: ")
                    .appendDescriptionOf(matcher)
                    .appendText("\n     but: ");
            matcher.describeMismatch(condition.call(), description);

            throw new AssertionError(description.toString());
        }
    }

    public static void assertThatWithinSeconds(String reason, boolean assertion) {
        if (!assertion) {
            throw new AssertionError(reason);
        }
    }
}
