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

import hu.blackbelt.judo.runtime.core.utils.RuntimeVariableResolver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * The settings of the platform on Karaf (environment variables {@code JUDO_PLATFORM_*}) with the same names and defaults.
 * Every setting of the Karaf configuration templates belongs to exactly one group, see {@code PlatformSettingsTest}:
 * <ul>
 * <li>{@link #DEFAULTS}, {@link #POOL}, {@link #MAIL} and {@link #MAIL_SERVER}: supported;</li>
 * <li>{@link #FIXED}: only the listed values are supported, another value is an error;</li>
 * <li>{@link #WITHOUT_EFFECT}: configures parts of Karaf that do not exist here.</li>
 * </ul>
 */
final class PlatformSettings {

    /** Settings that do not exist on Karaf: there the port is in org.ops4j.pax.web.cfg, and every model is a bundle. */
    static final Map<String, String> OWN = Map.of(
            "modelName", "",
            "httpPort", "8181",
            "httpStopTimeout", "10");

    static final Map<String, String> DEFAULTS = Map.ofEntries(
            Map.entry("rdbmsDialect", "hsqldb"),
            Map.entry("rdbmsDbHost", "localhost"),
            Map.entry("rdbmsDbPort", "5432"),
            Map.entry("rdbmsDbDatabase", "judo"),
            Map.entry("rdbmsDbUser", "judo"),
            Map.entry("rdbmsDbPassword", "judo"),
            Map.entry("rdbmsIgnoreVersionCheck", "false"),
            Map.entry("databaseRetryMaxAttempts", "1000"),
            Map.entry("databaseRetryExponentialBackoff", "true"),
            Map.entry("databaseRetryWaitDuration", "1000"),
            Map.entry("sequenceStart", "1"),
            Map.entry("sequenceIncrement", "1"),
            Map.entry("sequenceCreateIfNotExists", "true"),
            Map.entry("optimisticLockEnabled", "true"),
            Map.entry("daoChunkSize", "1000"),
            Map.entry("daoMaximumRecursionCount", "3"),
            Map.entry("queryModelMode", "auto"),
            Map.entry("defaultZoneId", ""),
            Map.entry("defaultExporter", "jxls"),
            Map.entry("logSmtpServer", "true"),
            Map.entry("logSmtpServerHost", "localhost"),
            Map.entry("logSmtpServerPort", "10025"),
            Map.entry("targetDatasourceModelName", ""),
            Map.entry("identifierSignerSecret", ""),
            Map.entry("filestore", ""),
            Map.entry("filestoreDirectory", ""),
            Map.entry("filestoreTokenExpiry", "1440"),
            Map.entry("uploadMaxSize", "52428800"),
            Map.entry("uploadNoDataTimeout", "20000"),
            Map.entry("slowUploadDelay", "0"),
            Map.entry("s3Bucket", ""),
            Map.entry("s3Region", "us-east-1"),
            Map.entry("s3AccessKey", ""),
            Map.entry("s3SecretKey", ""),
            Map.entry("s3Endpoint", ""),
            Map.entry("checkMappedActors", "true"),
            Map.entry("acceptableClients", ""),
            Map.entry("skipMissingSdkOperationsCheck", "false"),
            Map.entry("enableDefaultValidation", "true"),
            Map.entry("requiredStringValidatorOption", "ACCEPT_NON_EMPTY"),
            Map.entry("trimString", "false"),
            Map.entry("caseInsensitiveLike", "true"),
            Map.entry("metricsEnabled", "true"),
            Map.entry("metricsVerboseLog", "false"),
            Map.entry("metricsReturned", "false"),
            Map.entry("threadContextDebugThreadFork", "false"),
            Map.entry("threadInheritableContext", "true"),
            Map.entry("restApiRoot", "/api"),
            Map.entry("webApplicationIndex", "true"),
            Map.entry("webApplicationIndexRoot", "/apps"),
            Map.entry("cxfLoggingEnabled", "false"),
            Map.entry("cxfMetricsEnabled", "false"),
            Map.entry("cxfSkipDefaultJsonProviderRegistration", "true"),
            Map.entry("cxfWadlServiceDescriptionAvailable", "true"),
            Map.entry("cxfReturnRuntimeExceptions", "false"),
            Map.entry("cxfIncludeBusinessFaultCause", "false"),
            Map.entry("cxfLogException", "false"),
            Map.entry("corsAllowOrigin", "*"),
            Map.entry("corsAllowCredentials", "true"),
            Map.entry("corsAllowHeaders", "Content-Type,Origin,Accept,Authorization,X-Judo-SignedIdentifier,X-Judo-CountRecords,X-Judo-Mask,"
                    + "X-Judo-RequestParameters,X-Judo-MarkSelectedRangeItems"),
            Map.entry("corsExposeHeaders", "Content-Disposition,X-Exchange-Id,X-Fault,X-Judo-Count"),
            Map.entry("corsMaxAge", "-1"),
            Map.entry("corsPrefligthErrorStatus", "400"),
            Map.entry("corsBlockIfUnauthorized", "false"),
            Map.entry("corsDefaultOptionsMethodsHandlePreflight", "false"),
            Map.entry("keycloakAuthServerUrl", "http://localhost:8080/auth"),
            Map.entry("keycloakAuthPublicUrl", ""),
            Map.entry("keycloakUser", "admin"),
            Map.entry("keycloakPassword", "judo"),
            Map.entry("keycloakClientSecret", ""),
            Map.entry("userManagerEnabled", "true"),
            Map.entry("keycloakDefaultPasswordPolicy", "NO_PASSWORD"),
            Map.entry("keycloakUpdateExistingUsers", "true"),
            Map.entry("keycloakSupportLoginByEmail", "true"),
            Map.entry("keycloakHumanActorAccessType", "CONFIDENTIAL"),
            Map.entry("keycloakSystemActorAccessType", "BEARER_ONLY"),
            Map.entry("keycloakRequiredActionsOnUserCreate", ""),
            Map.entry("keycloakAsyncServiceCall", "true"),
            Map.entry("keycloakRetryMaxAttempts", "1000"),
            Map.entry("keycloakRetryExponentialBackoff", "true"),
            Map.entry("keycloakRetryWaitDuration", "1000"));

    /** hikariXyz is the property xyz of the connection pool. Only given values are set. */
    static final Set<String> POOL = Set.of("hikariAllowPoolSuspension", "hikariCatalog", "hikariConnectionInitSql", "hikariConnectionTestQuery",
            "hikariConnectionTimeout", "hikariIdleTimeout", "hikariInitializationFailTimeout", "hikariIsolateInternalQueries", "hikariKeepaliveTime",
            "hikariLeakDetectionThreshold", "hikariMaxLifetime", "hikariMaximumPoolSize", "hikariMinimumIdle", "hikariPoolName", "hikariReadOnly",
            "hikariRegisterMbeans", "hikariTransactionIsolation", "hikariValidationTimeout");

    /** The first value is the default of Karaf. */
    static final Map<String, List<String>> FIXED = Map.ofEntries(
            Map.entry("rdbmsDbPool", List.of("hikari")),
            Map.entry("rdbmsDbXa", List.of("false")),
            Map.entry("managedDatasourceFactory", List.of("none")),
            // one application has one database, so both ways to find it have the same result
            Map.entry("dao", List.of("rdbms-dao-datasource-tracked", "rdbms-dao-datasource-single")),
            Map.entry("sequenceType", List.of("rdbms")),
            Map.entry("identifierProvider", List.of("UUID")),
            Map.entry("identifierSignerAlgorithm", List.of("HS512")),
            Map.entry("identifierSignerKeys", List.of("")),
            Map.entry("dispatcher", List.of("default")),
            Map.entry("accessManager", List.of("default")),
            Map.entry("coercerFactory", List.of("default")),
            Map.entry("context", List.of("thread")),
            Map.entry("jaxrs", List.of("cxf")),
            Map.entry("enableMinLengthValidation", List.of("true")),
            Map.entry("enableMaxLengthValidation", List.of("true")),
            Map.entry("enablePatternValidation", List.of("true")),
            Map.entry("enablePrecisionValidation", List.of("true")),
            Map.entry("enableRangeValidation", List.of("true")),
            Map.entry("enableAttributeUniqueValidation", List.of("true")),
            // every generated REST application refers to the login interceptor of Keycloak
            Map.entry("securityProvider", List.of("keycloak")),
            Map.entry("keycloakManagementEnabled", List.of("true")),
            Map.entry("metricsInfluxdb", List.of("false")));

    /** A schema of another version ends the start at once, nothing waits for its migration. */
    static final List<String> REJECTED = List.of("schemaRetryMaxAttempts", "schemaRetryExponentialBackoff", "schemaRetryWaitDuration");

    /** Properties of Jakarta Mail, see {@link #mail()}. Not set if they are empty. */
    static final List<String> MAIL = List.of(
            "mailSmtpConnectiontimeout", "mailSmtpTimeout", "mailSmtpWritetimeout", "mailSmtpFrom", "mailSmtpLocalhost", "mailSmtpLocaladdress",
            "mailSmtpLocalport", "mailSmtpEhlo", "mailSmtpAuth", "mailSmtpAuthMechanisms", "mailSmtpAuthLoginDisable", "mailSmtpAuthPlainDisable",
            "mailSmtpAuthDigestMd5Disable", "mailSmtpAuthNtlmDisable", "mailSmtpAuthNtlmDomain", "mailSmtpAuthNtlmFlags",
            "mailSmtpAuthXoauth2Disable", "mailSmtpSubmitter", "mailSmtpDsnNotify", "mailSmtpDsnRet", "mailSmtpAllow8bitmime", "mailSmtpSendpartial",
            "mailSmtpSaslEnable", "mailSmtpSaslMechanisms", "mailSmtpSaslAuthorizationid", "mailSmtpSaslRealm", "mailSmtpSaslUsecanonicalhostname",
            "mailSmtpQuitwait", "mailSmtpReportsuccess", "mailSmtpSocketFactoryClass", "mailSmtpSocketFactoryFallback", "mailSmtpSocketFactoryPort",
            "mailSmtpSslEnable", "mailSmtpSslCheckserveridentity", "mailSmtpSslTrust", "mailSmtpSslSocketFactoryClass",
            "mailSmtpSslSocketFactoryPort", "mailSmtpSslProtocols", "mailSmtpSslCiphersuites", "mailSmtpStarttlsEnable", "mailSmtpStarttlsRequired",
            "mailSmtpProxyHost", "mailSmtpProxyPort", "mailSmtpProxyUser", "mailSmtpProxyPassword", "mailSmtpSocksHost", "mailSmtpSocksPort",
            "mailSmtpMailextension", "mailSmtpUserset", "mailSmtpNoopStrict", "mailDebug");

    /** Their default depends on logSmtpServer, see {@link #mail()}. */
    static final List<String> MAIL_SERVER = List.of("mailSmtpHost", "mailSmtpPort", "mailSmtpUser", "mailSmtpPassword");

    static final String WITHOUT_EFFECT = "applicationBanner.*|bundleWatcher|influx.*|modelPipeline.*";

    private final RuntimeVariableResolver variables;
    private final Map<String, String> known = new HashMap<>(DEFAULTS);

    PlatformSettings(final RuntimeVariableResolver variables) {
        this.variables = variables;
        known.putAll(OWN);
        check();
    }

    private void check() {
        final List<String> errors = new ArrayList<>();
        new TreeMap<>(FIXED).forEach((name, supported) -> {
            final String value = variables.getVariableAsString(name, null);
            if (value != null && !supported.contains(value)) {
                errors.add(variable(name) + (supported.equals(List.of("")) ? " (not supported)" : "=" + value + " (supported: " + String.join(", ", supported) + ")"));
            }
        });
        REJECTED.stream().filter(name -> variables.getVariableAsString(name, null) != null)
                .forEach(name -> errors.add(variable(name) + " (not supported: a schema of another version ends the start at once)"));
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("Settings that work only on Karaf:\n  " + String.join("\n  ", errors));
        }
    }

    String text(final String name) {
        return variables.getVariableAsString(name, defaultOf(name));
    }

    /** null if the setting is empty or missing. */
    String optionalText(final String name) {
        final String value = text(name);
        return value.isBlank() ? null : value;
    }

    /** For the settings that have another default in one part of the platform. */
    String text(final String name, final String otherDefault) {
        return variables.getVariableAsString(name, otherDefault);
    }

    boolean flag(final String name) {
        return variables.getVariableAsBoolean(name, Boolean.valueOf(defaultOf(name)));
    }

    int integer(final String name) {
        return variables.getVariableAsInteger(name, Integer.valueOf(defaultOf(name)));
    }

    long longInteger(final String name) {
        return variables.getVariableAsLong(name, Long.valueOf(defaultOf(name)));
    }

    Map<String, String> pool() {
        final Map<String, String> pool = new LinkedHashMap<>();
        pool.put("registerMbeans", "true");
        for (String name : POOL) {
            final String value = variables.getVariableAsString(name, null);
            if (value != null && !value.isEmpty()) {
                final String property = name.substring("hikari".length());
                pool.put(property.substring(0, 1).toLowerCase(Locale.ROOT) + property.substring(1), value);
            }
        }
        return pool;
    }

    /**
     * The properties of the mail server with the rules of Karaf. Empty if there is no email service: without the log
     * server it needs a host, a user and a password.
     */
    Map<String, Object> mail() {
        final boolean log = flag("logSmtpServer");
        if (!log && Stream.of("mailSmtpHost", "mailSmtpUser", "mailSmtpPassword").anyMatch(name -> variables.getVariableAsString(name, "").isEmpty())) {
            return Map.of();
        }
        final Map<String, Object> mail = new HashMap<>();
        mail.put("mail.smtp.user", variables.getVariableAsString("mailSmtpUser", "user"));
        mail.put("mail.smtp.password", variables.getVariableAsString("mailSmtpPassword", "password"));
        mail.put("mail.smtp.host", variables.getVariableAsString("mailSmtpHost", "localhost"));
        mail.put("mail.smtp.port", variables.getVariableAsString("mailSmtpPort", log ? "10025" : "25"));
        for (String name : MAIL) {
            final String value = variables.getVariableAsString(name, null);
            if (value != null && !value.isEmpty()) {
                mail.put(mailProperty(name), value);
            }
        }
        return mail;
    }

    /** mailSmtpStarttlsEnable to mail.smtp.starttls.enable. */
    static String mailProperty(final String name) {
        return name.replaceAll("([A-Z])", ".$1").toLowerCase(Locale.ROOT).replace("digest.md5", "digest-md5").replace("socket.factory", "socketFactory");
    }

    private String defaultOf(final String name) {
        final String value = known.get(name);
        if (value == null) {
            throw new IllegalStateException("Unknown setting " + name);
        }
        return value;
    }

    /** rdbmsDbHost to JUDO_PLATFORM_RDBMS_DB_HOST. */
    static String variable(final String name) {
        return RuntimeVariableResolver.DEFAULT_PREFIX + name.replaceAll("([A-Z])", "_$1").toUpperCase(Locale.ROOT);
    }
}
