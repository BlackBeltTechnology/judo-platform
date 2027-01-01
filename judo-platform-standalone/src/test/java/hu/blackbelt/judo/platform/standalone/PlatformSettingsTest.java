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

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.util.PropertyElf;
import hu.blackbelt.judo.runtime.core.utils.RuntimeVariableResolver;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformSettingsTest {

    private static final Path TEMPLATES = Path.of("../judo-platform-config-templates/src/main/resources/judo-platform-config-templates");
    private static final Pattern VARIABLE = Pattern.compile("(?<![\\w.])([a-z]\\w*)\\s*(?:!\\s*\"([^\"]*)\"|\\?has_content|!?})");

    /** Defaults that are different on purpose, or that the templates themselves have twice with different values. */
    private static final Map<String, Set<String>> OTHER_DEFAULTS = Map.of(
            // for the embedded HSQLDB, which is always empty at the start
            "rdbmsIgnoreVersionCheck", Set.of("true"),
            // of the file store
            "corsAllowHeaders", Set.of("Content-Type,Origin,Accept,Authorization"),
            "corsExposeHeaders", Set.of("Content-Disposition,Content-Type"));

    /** Name to default values. */
    private static Map<String, Set<String>> settingsOfKaraf() throws IOException {
        final Map<String, Set<String>> settings = new TreeMap<>();
        try (Stream<Path> files = Files.list(TEMPLATES)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".template") || f.toString().endsWith(".xml")).toList()) {
                final String content = Files.readString(file);
                final Matcher expression = Pattern.compile(file.toString().endsWith(".xml") ? "<condition>(.*?)</condition>" : "\\$\\{.*?}|<#(?:if|elseif)[^>]*>", Pattern.DOTALL)
                        .matcher(content);
                while (expression.find()) {
                    final Matcher variable = VARIABLE.matcher(expression.group());
                    while (variable.find()) {
                        final Set<String> defaults = settings.computeIfAbsent(variable.group(1), name -> new TreeSet<>());
                        if (variable.group(2) != null) {
                            defaults.add(variable.group(2));
                        }
                    }
                }
            }
        }
        return settings;
    }

    private static List<String> groups(final String name) {
        return Stream.of(
                PlatformSettings.DEFAULTS.containsKey(name) ? "supported" : null,
                PlatformSettings.POOL.contains(name) ? "pool" : null,
                PlatformSettings.FIXED.containsKey(name) ? "fixed" : null,
                PlatformSettings.REJECTED.contains(name) ? "rejected" : null,
                PlatformSettings.MAIL.contains(name) ? "mail" : null,
                PlatformSettings.MAIL_SERVER.contains(name) ? "mail server" : null,
                name.matches(PlatformSettings.WITHOUT_EFFECT) ? "without effect" : null).filter(group -> group != null).toList();
    }

    /** A new setting of Karaf fails here until somebody decides what the standalone application does with it. */
    @Test
    void everySettingOfKarafBelongsToOneGroup() throws IOException {
        final Map<String, Set<String>> karaf = settingsOfKaraf();
        assertTrue(karaf.size() > 150, "found only " + karaf.keySet());

        final Map<String, List<String>> wrong = new TreeMap<>();
        karaf.keySet().stream().filter(name -> groups(name).size() != 1).forEach(name -> wrong.put(name, groups(name)));
        assertEquals(Map.of(), wrong);

        final Set<String> unknown = new TreeSet<>(PlatformSettings.DEFAULTS.keySet());
        unknown.addAll(PlatformSettings.POOL);
        unknown.addAll(PlatformSettings.FIXED.keySet());
        unknown.addAll(PlatformSettings.REJECTED);
        unknown.removeAll(karaf.keySet());
        assertEquals(Set.of(), unknown, "not known on Karaf");
    }

    @Test
    void defaultsAreThoseOfKaraf() throws IOException {
        final Map<String, String> wrong = new TreeMap<>();
        settingsOfKaraf().forEach((name, defaults) -> {
            final String expected = PlatformSettings.DEFAULTS.containsKey(name) ? PlatformSettings.DEFAULTS.get(name)
                    : PlatformSettings.FIXED.containsKey(name) ? PlatformSettings.FIXED.get(name).get(0) : null;
            final Set<String> others = new TreeSet<>(defaults);
            others.removeAll(OTHER_DEFAULTS.getOrDefault(name, Set.of()));
            if (expected != null && !others.equals(Set.of(expected)) && !(others.isEmpty() && expected.isEmpty())) {
                wrong.put(name, expected + " is " + defaults + " on Karaf");
            }
        });
        assertEquals(Map.of(), wrong);
    }

    /** Settings of the pool that are not given stay unset, so the defaults of the pool have to be those of Karaf. */
    @Test
    void defaultsOfThePoolAreThoseOfKaraf() throws IOException {
        final HikariConfig pool = new HikariConfig();
        PropertyElf.setTargetFromProperties(pool, properties(settings(Map.of()).pool()));
        final Map<String, String> wrong = new TreeMap<>();
        settingsOfKaraf().forEach((name, defaults) -> {
            if (PlatformSettings.POOL.contains(name) && !defaults.isEmpty()) {
                final String property = name.substring(6, 7).toLowerCase() + name.substring(7);
                final Object value = PropertyElf.getProperty(property, pool);
                // -1: the pool uses 10 then
                if (!defaults.contains(String.valueOf(value)) && !(property.equals("maximumPoolSize") && value.equals(-1))) {
                    wrong.put(name, value + " is " + defaults + " on Karaf");
                }
            }
        });
        assertEquals(Map.of(), wrong);
    }

    @Test
    void valuesOfTheEnvironment() {
        final PlatformSettings settings = settings(Map.of("JUDO_PLATFORM_RDBMS_DB_PORT", "15432", "JUDO_PLATFORM_CORS_ALLOW_ORIGIN", "http://a",
                "JUDO_PLATFORM_TRIM_STRING", "true", "JUDO_PLATFORM_KEYCLOAK_RETRY_WAIT_DURATION", "5",
                "JUDO_PLATFORM_HIKARI_MAXIMUM_POOL_SIZE", "3", "JUDO_PLATFORM_HIKARI_CATALOG", ""));

        assertEquals(15432, settings.integer("rdbmsDbPort"));
        assertEquals("http://a", settings.text("corsAllowOrigin"));
        assertTrue(settings.flag("trimString"));
        assertEquals(5, settings.longInteger("keycloakRetryWaitDuration"));
        assertEquals(Map.of("registerMbeans", "true", "maximumPoolSize", "3"), settings.pool());
        assertEquals("localhost", settings.text("rdbmsDbHost"));
        assertEquals(null, settings.optionalText("defaultZoneId"));
    }

    /** What the deployments of existing applications set. */
    @Test
    void usualEnvironmentOfKarafIsAccepted() {
        settings(Map.of("JUDO_PLATFORM_BUNDLE_WATCHER", "false", "JUDO_PLATFORM_FILESTORE", "rdbms", "JUDO_PLATFORM_LOG_SMTP_SERVER", "true",
                "JUDO_PLATFORM_DAO", "rdbms-dao-datasource-single", "JUDO_PLATFORM_METRICS_ENABLED", "false", "JUDO_PLATFORM_RDBMS_DIALECT", "postgresql"));
    }

    @Test
    void mailPropertiesAreThoseOfKaraf() throws IOException {
        final Matcher property = Pattern.compile("^(mail\\S*) = \\$\\{(\\w+)", Pattern.MULTILINE)
                .matcher(Files.readString(TEMPLATES.resolve("hu.blackbelt.email.impl.JavaMailSenderActivator.template")));
        final Map<String, String> karaf = new TreeMap<>();
        while (property.find()) {
            karaf.put(property.group(2), property.group(1));
        }
        final Map<String, String> standalone = new TreeMap<>();
        Stream.of(PlatformSettings.MAIL, PlatformSettings.MAIL_SERVER).flatMap(List::stream).forEach(name -> standalone.put(name, PlatformSettings.mailProperty(name)));
        assertEquals(karaf, standalone);
    }

    @Test
    void mailServer() {
        assertEquals(Map.of("mail.smtp.host", "localhost", "mail.smtp.port", "10025", "mail.smtp.user", "user", "mail.smtp.password", "password"), settings(Map.of()).mail());
        assertEquals(Map.of(), settings(Map.of("JUDO_PLATFORM_LOG_SMTP_SERVER", "false", "JUDO_PLATFORM_MAIL_SMTP_HOST", "smtp")).mail());
        assertEquals(Map.of("mail.smtp.host", "smtp", "mail.smtp.port", "25", "mail.smtp.user", "u", "mail.smtp.password", "p", "mail.smtp.auth.digest-md5.disable", "true"),
                settings(Map.of("JUDO_PLATFORM_LOG_SMTP_SERVER", "false", "JUDO_PLATFORM_MAIL_SMTP_HOST", "smtp", "JUDO_PLATFORM_MAIL_SMTP_USER", "u",
                        "JUDO_PLATFORM_MAIL_SMTP_PASSWORD", "p", "JUDO_PLATFORM_MAIL_SMTP_AUTH_DIGEST_MD5_DISABLE", "true", "JUDO_PLATFORM_MAIL_SMTP_FROM", "")).mail());
    }

    @Test
    void valuesThatWorkOnlyOnKarafAreErrors() {
        final IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> settings(Map.of("JUDO_PLATFORM_RDBMS_DB_XA", "true",
                "JUDO_PLATFORM_IDENTIFIER_SIGNER_KEYS", "secret-value", "JUDO_PLATFORM_SCHEMA_RETRY_MAX_ATTEMPTS", "5")));

        assertEquals("""
                Settings that work only on Karaf:
                  JUDO_PLATFORM_IDENTIFIER_SIGNER_KEYS (not supported)
                  JUDO_PLATFORM_RDBMS_DB_XA=true (supported: false)
                  JUDO_PLATFORM_SCHEMA_RETRY_MAX_ATTEMPTS (not supported: a schema of another version ends the start at once)""", e.getMessage());
    }

    private static PlatformSettings settings(final Map<String, String> environment) {
        return new PlatformSettings(resolver(environment));
    }

    static RuntimeVariableResolver resolver(final Map<String, String> environment) {
        return RuntimeVariableResolver.builder().environment(environment).systemProperties(new Properties()).build();
    }

    private static Properties properties(final Map<String, String> values) {
        final Properties properties = new Properties();
        properties.putAll(values);
        return properties;
    }
}
