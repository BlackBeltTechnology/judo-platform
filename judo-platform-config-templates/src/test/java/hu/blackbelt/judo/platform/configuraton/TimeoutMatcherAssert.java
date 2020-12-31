package hu.blackbelt.judo.platform.configuraton;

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
