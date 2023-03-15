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
import org.hamcrest.Factory;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;

import java.util.Dictionary;
import java.util.Enumeration;
import java.util.Map;
import java.util.Map.Entry;

import static org.hamcrest.core.IsAnything.anything;
import static org.hamcrest.core.IsEqual.equalTo;

public class IsDictionaryContaining<K,V> extends TypeSafeMatcher<Dictionary<? extends K, ? extends V>> {
    private final Matcher<? super K> keyMatcher;
    private final Matcher<? super V> valueMatcher;

    public IsDictionaryContaining(Matcher<? super K> keyMatcher, Matcher<? super V> valueMatcher) {
        this.keyMatcher = keyMatcher;
        this.valueMatcher = valueMatcher;
    }

    @Override
    public boolean matchesSafely(Dictionary<? extends K, ? extends V> map) {

        Enumeration<? extends K> keys = map.keys();
        while (keys.hasMoreElements()) {
            K key = keys.nextElement();
            V value = map.get(key);
            if (keyMatcher.matches(key) && valueMatcher.matches(value)) {
                return true;
            }

        }
        return false;
    }

    @Override
    public void describeMismatchSafely(Dictionary<? extends K, ? extends V> map, Description mismatchDescription) {
        mismatchDescription.appendText("dictionary was ").appendValueList("[", ", ", "]", map.toString());
    }

    @Override
    public void describeTo(Description description) {
        description.appendText("dictionary containing [")
                .appendDescriptionOf(keyMatcher)
                .appendText("->")
                .appendDescriptionOf(valueMatcher)
                .appendText("]");
    }

    /**
     * Creates a matcher for {@link java.util.Dictionary}s matching when the examined {@link java.util.Dictionary} contains
     * at least one entry whose key satisfies the specified <code>keyMatcher</code> <b>and</b> whose
     * value satisfies the specified <code>valueMatcher</code>.
     * <p/>
     * For example:
     * <pre>assertThat(myMap, hasEntry(equalTo("bar"), equalTo("foo")))</pre>
     *
     * @param keyMatcher
     *     the key matcher that, in combination with the valueMatcher, must be satisfied by at least one entry
     * @param valueMatcher
     *     the value matcher that, in combination with the keyMatcher, must be satisfied by at least one entry
     */
    @Factory
    public static <K,V> Matcher<Dictionary<? extends K,? extends V>> hasEntry(Matcher<? super K> keyMatcher, Matcher<? super V> valueMatcher) {
        return new IsDictionaryContaining<>(keyMatcher, valueMatcher);
    }

    /**
     * Creates a matcher for {@link java.util.Dictionary}s matching when the examined {@link java.util.Dictionary} contains
     * at least one entry whose key equals the specified <code>key</code> <b>and</b> whose value equals the
     * specified <code>value</code>.
     * <p/>
     * For example:
     * <pre>assertThat(myMap, hasEntry("bar", "foo"))</pre>
     *
     * @param key
     *     the key that, in combination with the value, must be describe at least one entry
     * @param value
     *     the value that, in combination with the key, must be describe at least one entry
     */
    @Factory
    public static <K,V> Matcher<Dictionary<? extends K,? extends V>> hasEntry(K key, V value) {
        return new IsDictionaryContaining<>(equalTo(key), equalTo(value));
    }

    /**
     * Creates a matcher for {@link java.util.Dictionary}s matching when the examined {@link java.util.Dictionary} contains
     * at least one key that satisfies the specified matcher.
     * <p/>
     * For example:
     * <pre>assertThat(myMap, hasKey(equalTo("bar")))</pre>
     *
     * @param keyMatcher
     *     the matcher that must be satisfied by at least one key
     */
    @Factory
    public static <K> Matcher<Dictionary<? extends K, ?>> hasKey(Matcher<? super K> keyMatcher) {
        return new IsDictionaryContaining<K,Object>(keyMatcher, anything());
    }

    /**
     * Creates a matcher for {@link java.util.Dictionary}s matching when the examined {@link java.util.Dictionary} contains
     * at least one key that is equal to the specified key.
     * <p/>
     * For example:
     * <pre>assertThat(myMap, hasKey("bar"))</pre>
     *
     * @param key
     *     the key that satisfying maps must contain
     */
    @Factory
    public static <K> Matcher<Dictionary<? extends K, ?>> hasKey(K key) {
        return new IsDictionaryContaining<K,Object>(equalTo(key), anything());
    }

    /**
     * Creates a matcher for {@link java.util.Dictionary}s matching when the examined {@link java.util.Dictionary} contains
     * at least one value that satisfies the specified valueMatcher.
     * <p/>
     * For example:
     * <pre>assertThat(myMap, hasValue(equalTo("foo")))</pre>
     *
     * @param valueMatcher
     *     the matcher that must be satisfied by at least one value
     */
    @Factory
    public static <V> Matcher<Dictionary<?, ? extends V>> hasValue(Matcher<? super V> valueMatcher) {
        return new IsDictionaryContaining<Object,V>(anything(), valueMatcher);
    }

    /**
     * Creates a matcher for {@link java.util.Dictionary}s matching when the examined {@link java.util.Dictionary} contains
     * at least one value that is equal to the specified value.
     * <p/>
     * For example:
     * <pre>assertThat(myMap, hasValue("foo"))</pre>
     *
     * @param value
     *     the value that satisfying maps must contain
     */
    @Factory
    public static <V> Matcher<Dictionary<?, ? extends V>> hasValue(V value) {
        return new IsDictionaryContaining<Object,V>(anything(), equalTo(value));
    }
}
