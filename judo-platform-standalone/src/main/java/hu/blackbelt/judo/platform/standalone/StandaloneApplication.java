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

import com.google.inject.Binder;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.Module;
import com.google.inject.Singleton;
import com.google.inject.TypeLiteral;
import com.google.inject.multibindings.MapBinder;
import com.google.inject.multibindings.Multibinder;
import com.google.inject.util.Modules;
import hu.blackbelt.jaxrs.CxfContext;
import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.security.OpenIdConfigurationProvider;
import hu.blackbelt.judo.runtime.core.filestore.guice.FileStoreType;
import hu.blackbelt.judo.runtime.core.filestore.guice.JudoFileStoreModule;
import hu.blackbelt.judo.runtime.core.filestore.guice.JudoFileStoreModule.JudoFileStoreModuleConfiguration;
import hu.blackbelt.judo.runtime.core.PlatformTimeZone;
import hu.blackbelt.judo.runtime.core.accessmanager.api.AuthenticationInterceptor;
import hu.blackbelt.judo.runtime.core.accessmanager.api.AuthenticationInterceptorProvider;
import hu.blackbelt.judo.runtime.core.component.ApplicationModule;
import hu.blackbelt.judo.runtime.core.dao.rdbms.Dialect;
import hu.blackbelt.judo.runtime.core.dao.rdbms.hsqldb.HsqldbDialect;
import hu.blackbelt.judo.runtime.core.dao.rdbms.postgresql.PostgresqlDialect;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionProvider;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionRegistry;
import hu.blackbelt.judo.runtime.core.dispatcher.OperationCallInterceptor;
import hu.blackbelt.judo.runtime.core.dispatcher.OperationCallInterceptorProvider;
import hu.blackbelt.judo.runtime.core.export.JxlsExport;
import hu.blackbelt.judo.runtime.core.guice.JudoDefaultModule;
import hu.blackbelt.judo.runtime.core.guice.JudoModelLoader;
import hu.blackbelt.judo.runtime.core.guice.dao.rdbms.hsqldb.JudoHsqldbModule;
import hu.blackbelt.judo.runtime.core.guice.dao.rdbms.postgresql.JudoPostgresqlModule;
import hu.blackbelt.judo.runtime.core.guice.dispatcher.InitializerScriptExecutor;
import hu.blackbelt.judo.runtime.core.jaxrs.cxf.server.guice.JudoCxfModule;
import hu.blackbelt.judo.runtime.core.jaxrs.cxf.server.guice.providers.CxfJaxrsServerProvider;
import hu.blackbelt.judo.runtime.core.jetty.guice.JettyContainer;
import hu.blackbelt.judo.runtime.core.jetty.guice.JudoJettyModule;
import hu.blackbelt.judo.runtime.core.security.keycloak.guice.JudoKeycloakModule;
import hu.blackbelt.judo.runtime.core.utils.RuntimeVariableResolver;
import hu.blackbelt.osgi.filestore.filesystem.FileSystemFileStoreService;
import org.apache.cxf.endpoint.Server;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import jakarta.ws.rs.core.Application;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URL;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * A JUDO application without Karaf, in a plain Java process. It runs the same jars as Karaf, by the Guice modules that
 * are generated when the application is built.
 * <p>
 * The HTTP port is opened last, so a request never meets an application that is not ready. If a step fails, everything
 * that was started before it is stopped, and {@link #start} throws the cause.
 */
public final class StandaloneApplication implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(StandaloneApplication.class);

    private static final String MODEL_NAME = "judo.model.name";
    /** The functions of the operations in Java, from the generated module. Empty if the application has no implementation. */
    private static final TypeLiteral<Map<String, Optional<Function<Payload, Payload>>>> OPERATIONS = new TypeLiteral<>() { };

    private final PlatformSettings settings;
    private final Map<String, Map<String, Object>> configurations;
    private final ClassLoader loader;
    private final Predicate<URL> applicationManifests;
    private final UnaryOperator<Module> adaptation;
    private final Deque<Step> started = new ArrayDeque<>();
    private Injector injector;

    private record Step(String name, AutoCloseable close) {
    }

    private StandaloneApplication(final PlatformSettings settings, final Map<String, Map<String, Object>> configurations, final ClassLoader loader,
                                  final Predicate<URL> applicationManifests, final UnaryOperator<Module> adaptation) {
        this.adaptation = adaptation;
        this.configurations = configurations;
        this.settings = settings;
        this.loader = loader;
        this.applicationManifests = applicationManifests;
    }

    /**
     * @param variables            the settings, by the names of the environment variables on Karaf
     * @param configurations       the properties of the components, by the name of the configuration
     * @param loader               contains the platform and the jars of the application
     * @param applicationManifests selects the jars of the application by the URL of their manifest
     */
    public static StandaloneApplication start(final RuntimeVariableResolver variables, final Map<String, Map<String, Object>> configurations, final ClassLoader loader,
                                              final Predicate<URL> applicationManifests) {
        return start(variables, configurations, loader, applicationManifests, UnaryOperator.identity());
    }

    /** @param adaptation replaces parts of the platform in tests */
    static StandaloneApplication start(final RuntimeVariableResolver variables, final Map<String, Map<String, Object>> configurations, final ClassLoader loader,
                                       final Predicate<URL> applicationManifests, final UnaryOperator<Module> adaptation) {
        final StandaloneApplication application = new StandaloneApplication(new PlatformSettings(variables), configurations, loader, applicationManifests, adaptation);
        try {
            application.start();
        } catch (Exception | LinkageError e) {
            application.close();
            throw e instanceof RuntimeException runtimeException ? runtimeException : new IllegalStateException("The application did not start", e);
        }
        return application;
    }

    private void start() throws Exception {
        final long begin = System.nanoTime();
        final String modelName = modelName();
        final Dialect dialect = dialect();
        log.info("Starting {} on {}", modelName, dialect.getName());

        if (dialect instanceof PostgresqlDialect) {
            new DatabaseConnection(settings).await();
        }

        final JudoModelLoader models = JudoModelLoader.loadFromClassloader(modelName, loader, dialect, false, true);
        final ApplicationModule application = new ApplicationModule(modelName, configurations).scan(loader, applicationManifests);
        final Frontends frontends = Frontends.scan(loader, applicationManifests);
        final ScriptOperations scripts = ScriptOperations.load(modelName, models.getAsmModel(), loader);
        onClose("script operations", scripts);

        injector = Guice.createInjector(application, adaptation.apply(Modules.combine(modules(application, models, dialect))));
        onClose("database connections", () -> {
            if (injector.getInstance(DataSource.class) instanceof AutoCloseable pool) {
                pool.close();
            }
        });

        onClose("components", application::stop);
        application.start(injector);
        registerOperations(scripts);
        addInterceptors(modelName, application, AuthenticationInterceptor.class, injector.getInstance(AuthenticationInterceptorProvider.class).getAuthenticationInterceptors());
        addInterceptors(modelName, application, OperationCallInterceptor.class, injector.getInstance(OperationCallInterceptorProvider.class).getCallOperationInterceptors());
        injector.getInstance(InitializerScriptExecutor.class).execute();

        final JettyContainer server = injector.getInstance(JettyContainer.class);
        new HealthServlet(health(), modelName).mount(server.getServletContextHandler());
        injector.getInstance(ApplicationServlets.class).mount(server.getServletContextHandler());
        frontends.mount(server.getServletContextHandler(), settings.flag("webApplicationIndex") ? path("webApplicationIndexRoot") : null);

        final CxfJaxrsServerProvider.ServerHolder endpoints = injector.getInstance(CxfJaxrsServerProvider.ServerHolder.class);
        onClose("REST applications", () -> endpoints.getServers().values().forEach(Server::destroy));
        final ScheduledJobs jobs = new ScheduledJobs(modelName, application.getAll(Runnable.class), settings.integer("httpStopTimeout"),
                injector.getInstance(SpringUserTransaction.class)::rollbackAfter);
        onClose("running jobs", jobs);
        onClose("web server", server::stop);
        onClose("schedule of the jobs", jobs::pause);
        server.start();
        jobs.start();
        log.info("{} is ready on port {} after {} ms", modelName, server.getPort(), (System.nanoTime() - begin) / 1_000_000);
    }

    private HealthCheck health() {
        final HealthCheck health = new HealthCheck(injector.getInstance(DispatcherFunctionProvider.class), settings.flag("skipMissingSdkOperationsCheck"),
                injector.getInstance(OpenIdConfigurationProvider.class));
        onClose("health check", health);
        return health;
    }

    /** Without the slash at the end, empty for the root. */
    private String path(final String setting) {
        final String path = settings.text(setting).replaceAll("^/+|/+$", "");
        return path.isEmpty() ? "" : "/" + path;
    }

    private void registerOperations(final ScriptOperations scripts) {
        final DispatcherFunctionRegistry operations = (DispatcherFunctionRegistry) injector.getInstance(DispatcherFunctionProvider.class);
        injector.getInstance(Key.get(OPERATIONS)).forEach((name, function) -> function.ifPresent(f -> operations.register(name, f, false)));
        scripts.register(injector, operations);
        log.info("The application has {} operations in Java and {} script operations", operations.getSdkFunctions().size(), scripts.size());
        checkOperations(operations);
    }

    /** Karaf does not call interceptors without the name of the model either, but it says nothing. */
    private static <T> void addInterceptors(final String modelName, final ApplicationModule application, final Class<T> type, final Collection<T> interceptors) {
        for (ApplicationModule.Provided<T> interceptor : application.getAll(type)) {
            final Object model = interceptor.properties().get(MODEL_NAME);
            if (modelName.equals(model)) {
                interceptors.add(interceptor.instance());
            } else {
                log.warn("{} is not called: its property {} is {}, not {}", interceptor.instance().getClass().getName(), MODEL_NAME, model, modelName);
            }
        }
    }

    private void checkOperations(final DispatcherFunctionRegistry operations) {
        final List<String> missing = Stream.of(operations.getMissingSdkOperations(), operations.getMissingScripts())
                .flatMap(List::stream).map(AsmUtils::getOperationFQName).sorted().toList();
        if (missing.isEmpty()) {
            return;
        }
        final String message = "Operations of the model without an implementation: " + String.join(", ", missing);
        if (!settings.flag("skipMissingSdkOperationsCheck")) {
            throw new IllegalStateException(message);
        }
        log.warn(message);
    }

    private String modelName() throws IOException {
        final List<String> models = new ArrayList<>();
        for (URL manifest : Collections.list(loader.getResources("META-INF/MANIFEST.MF"))) {
            if (applicationManifests.test(manifest)) {
                models.addAll(ModelHeader.read(manifest));
            }
        }
        final String configured = settings.optionalText("modelName");
        if (configured == null && models.size() != 1) {
            throw new IllegalStateException(models.isEmpty() ? "No jar of the application contains a model"
                    : "The application has several models " + models + ", choose one with " + PlatformSettings.variable("modelName"));
        }
        final String name = configured == null ? models.get(0) : configured;
        final String target = settings.optionalText("targetDatasourceModelName");
        if (target != null && !target.equals(name)) {
            throw new IllegalArgumentException(PlatformSettings.variable("targetDatasourceModelName") + "=" + target + " is not the model of the application: " + name);
        }
        return name;
    }

    private Dialect dialect() {
        final String dialect = settings.text("rdbmsDialect");
        return switch (dialect) {
            case "postgresql" -> new PostgresqlDialect();
            case "hsqldb" -> new HsqldbDialect();
            default -> throw new IllegalArgumentException(PlatformSettings.variable("rdbmsDialect") + "=" + dialect + " (supported: postgresql, hsqldb)");
        };
    }

    /** The order is important: the schema is checked before the realm is written to Keycloak. */
    /** The names of the types are those of Karaf. There another name turns the file store off without a message. */
    private JudoFileStoreModuleConfiguration fileStore(final String modelName) {
        final String type = settings.text("filestore");
        final Map<String, FileStoreType> types = Map.of("filesystem", FileStoreType.FILESYSTEM, "rdbms", FileStoreType.RDBMS, "s3", FileStoreType.S3);
        if (!type.isEmpty() && !types.containsKey(type)) {
            throw new IllegalArgumentException(PlatformSettings.variable("filestore") + "=" + type + " (supported: filesystem, rdbms, s3)");
        }
        if (type.equals("filesystem")) {
            checkFileStoreDirectory(settings.text("filestoreDirectory"));
        }
        return JudoFileStoreModuleConfiguration.builder()
                .name(modelName)
                .type(types.get(type))
                .directory(settings.text("filestoreDirectory"))
                .s3Bucket(settings.text("s3Bucket"))
                .s3Region(settings.text("s3Region"))
                .s3AccessKey(settings.text("s3AccessKey"))
                .s3SecretKey(settings.text("s3SecretKey"))
                .s3Endpoint(settings.text("s3Endpoint"))
                .tokenSecret(settings.text("identifierSignerSecret"))
                .tokenExpiry(settings.integer("filestoreTokenExpiry"))
                .uploadMaxSize(settings.longInteger("uploadMaxSize"))
                .slowUploadDelay(settings.integer("slowUploadDelay"))
                .uploadNoDataTimeout(settings.integer("uploadNoDataTimeout"))
                .corsAllowOrigin(settings.text("corsAllowOrigin"))
                .corsAllowCredentials(settings.flag("corsAllowCredentials"))
                .corsAllowHeaders(settings.text("corsAllowHeaders", "Content-Type,Origin,Accept,Authorization"))
                .corsExposeHeaders(settings.text("corsExposeHeaders", "Content-Disposition,Content-Type"))
                .corsMaxAge(settings.integer("corsMaxAge"))
                .corsPreflightErrorStatus(settings.integer("corsPrefligthErrorStatus"))
                .build();
    }

    /**
     * Otherwise the application starts, and only the uploads fail. It happens after a switch from Karaf: its container
     * runs as root and owns the files.
     */
    static void checkFileStoreDirectory(final String configured) {
        final Path root = Path.of(configured.isEmpty() ? FileSystemFileStoreService.DEFAULT_ROOT : configured);
        final String message = PlatformSettings.variable("filestoreDirectory") + ": the user of this process cannot write the directory ";
        final List<Path> directories = new ArrayList<>(List.of(root));
        try {
            Files.createDirectories(root);
            // the files are in directories named by the first two characters of the id, at most 256: a chown without -R does not reach them
            try (Stream<Path> children = Files.list(root)) {
                children.filter(Files::isDirectory).sorted().forEach(directories::add);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException(message + root, e);
        }
        directories.stream().filter(directory -> !Files.isWritable(directory) || !Files.isExecutable(directory)).findFirst().ifPresent(directory -> {
            throw new IllegalArgumentException(message + directory);
        });
    }

    private List<Module> modules(final ApplicationModule application, final JudoModelLoader models, final Dialect dialect) {
        final List<Module> modules = new ArrayList<>();
        modules.add(JudoDefaultModule.builder()
                .judoModelLoader(models)
                .queryModelMode(settings.text("queryModelMode"))
                .platformZoneId(settings.optionalText("defaultZoneId"))
                // another name turns the export off, as on Karaf
                .export(settings.text("defaultExporter").equals("jxls") ? new JxlsExport(PlatformTimeZone.resolve(settings.text("defaultZoneId"))) : null)
                .rdbmsDaoOptimisticLockEnabled(settings.flag("optimisticLockEnabled"))
                .rdbmsDaoChunkSize(settings.integer("daoChunkSize"))
                .rdbmsDaoMaximumRecursionCount(settings.integer("daoMaximumRecursionCount"))
                .rdbmsSequenceStart(settings.longInteger("sequenceStart"))
                .rdbmsSequenceIncrement(settings.longInteger("sequenceIncrement"))
                .rdbmsSequenceCreateIfNotExists(settings.flag("sequenceCreateIfNotExists"))
                .rdbmsIgnoreVersionCheck(settings.flag("rdbmsIgnoreVersionCheck"))
                .actorResolverCheckMappedActors(settings.flag("checkMappedActors"))
                .actorResolverAcceptableClients(settings.optionalText("acceptableClients"))
                .dispatcherEnableDefaultValidation(settings.flag("enableDefaultValidation"))
                .dispatcherTrimString(settings.flag("trimString"))
                .dispatcherCaseInsensitiveLike(settings.flag("caseInsensitiveLike"))
                .dispatcherMetricsReturned(settings.flag("metricsReturned"))
                .metricsCollectorEnabled(settings.flag("metricsEnabled"))
                .metricsCollectorVerbose(settings.flag("metricsVerboseLog"))
                .payloadValidatorRequiredStringValidatorOption(settings.text("requiredStringValidatorOption"))
                .identifierSignerSecret(settings.optionalText("identifierSignerSecret"))
                .threadContextDebugThreadFork(settings.flag("threadContextDebugThreadFork"))
                .threadContextInheritableContext(settings.flag("threadInheritableContext"))
                .build());
        modules.add(dialect instanceof PostgresqlDialect ? postgresql() : JudoHsqldbModule.builder().build());
        modules.add(JudoJettyModule.builder()
                .jettyServerPort(settings.integer("httpPort"))
                .stopTimeout(settings.integer("httpStopTimeout"))
                .autoStart(false)
                .build());
        modules.add(new JudoFileStoreModule(fileStore(models.getAsmModel().getName())));
        modules.add(keycloak());
        // the REST applications answer only after the components have started, so the server must not be created eagerly
        modules.add(Modules.override(cxf()).with((Binder binder) ->
                binder.bind(CxfJaxrsServerProvider.ServerHolder.class).toProvider(CxfJaxrsServerProvider.class).in(Singleton.class)));
        modules.add(new ApplicationServices(application, settings, configurations));
        modules.add(StandaloneApplication::generated);
        return modules;
    }

    /** What the generated modules of the application use, and what they add to: an application may have no operations or no REST. */
    private static void generated(final Binder binder) {
        binder.bind(CxfContext.class).toInstance(new CxfContext());
        Multibinder.newSetBinder(binder, Application.class);
        MapBinder.newMapBinder(binder, new TypeLiteral<String>() { }, new TypeLiteral<Optional<Function<Payload, Payload>>>() { });
    }

    private Module postgresql() {
        final Map<String, String> pool = settings.pool();
        return JudoPostgresqlModule.builder()
                .host(settings.text("rdbmsDbHost"))
                .port(settings.integer("rdbmsDbPort"))
                .databaseName(settings.text("rdbmsDbDatabase"))
                .user(settings.text("rdbmsDbUser"))
                .password(settings.text("rdbmsDbPassword"))
                .poolSettings(pool)
                .build();
    }

    private Module keycloak() {
        final String serverUrl = settings.text("keycloakAuthServerUrl");
        final String publicUrl = settings.optionalText("keycloakAuthPublicUrl");
        return JudoKeycloakModule.builder()
                .keycloakServerUrl(serverUrl)
                .keycloakPublicUrl(publicUrl == null ? serverUrl : publicUrl)
                .keycloakAdminUser(settings.text("keycloakUser"))
                .keycloakAdminPassword(settings.text("keycloakPassword"))
                .keycloakClientSecret(settings.text("keycloakClientSecret"))
                .keycloakSecurityPasswordPolicyType(settings.text("keycloakDefaultPasswordPolicy"))
                .keycloakRealmSynchronizerSupportLoginByEmail(settings.flag("keycloakSupportLoginByEmail"))
                .keycloakRealmSynchronizerClientAccessTypeForHuman(settings.text("keycloakHumanActorAccessType"))
                .keycloakRealmSynchronizerClientAccessTypeForSystem(settings.text("keycloakSystemActorAccessType"))
                .keycloakRealmSynchronizerCorsAllowOrigin(settings.text("corsAllowOrigin"))
                // the start waits for the realm: before that nobody can log in
                .keycloakRealmSynchronizerAsyncServiceCall(false)
                .keycloakRealmSynchronizerRetryMaxAttempts(settings.integer("keycloakRetryMaxAttempts"))
                .keycloakRealmSynchronizerRetryExponentialBackoff(settings.flag("keycloakRetryExponentialBackoff"))
                .keycloakRealmSynchronizerRetryWaitDuration(settings.longInteger("keycloakRetryWaitDuration"))
                .keycloakUserManagerEnabled(settings.flag("userManagerEnabled"))
                .keycloakUserManagerUpdateExistingUsers(settings.flag("keycloakUpdateExistingUsers"))
                .keycloakUserManagerRequiredActions(settings.text("keycloakRequiredActionsOnUserCreate"))
                .keycloakUserManagerAsyncServiceCall(settings.flag("keycloakAsyncServiceCall"))
                .keycloakUserManagerRetryMaxAttempts(settings.integer("keycloakRetryMaxAttempts"))
                .keycloakUserManagerRetryExponentialBackoff(settings.flag("keycloakRetryExponentialBackoff"))
                .keycloakUserManagerRetryWaitDuration(settings.longInteger("keycloakRetryWaitDuration"))
                .build();
    }

    private Module cxf() {
        return JudoCxfModule.builder()
                .cxfJaxRsServerPath(settings.text("restApiRoot").replaceAll("^/+|/+$", ""))
                .cxfSkipDefaultJsonProviderRegistration(settings.flag("cxfSkipDefaultJsonProviderRegistration"))
                .cxfWadlServiceDescriptionAvailable(settings.flag("cxfWadlServiceDescriptionAvailable"))
                .cxfMetricsEnabled(settings.flag("cxfMetricsEnabled"))
                .cxfLoggingEnabled(settings.flag("cxfLoggingEnabled"))
                .cxfLogException(settings.flag("cxfLogException"))
                .cxfReturnRuntimeExceptions(settings.flag("cxfReturnRuntimeExceptions"))
                .cxfIncludeBusinessCause(settings.flag("cxfIncludeBusinessFaultCause"))
                .corsAllowOrigin(settings.text("corsAllowOrigin"))
                .corsAllowCredentials(settings.flag("corsAllowCredentials"))
                .corsAllowHeaders(settings.text("corsAllowHeaders"))
                .corsExposeHeaders(settings.text("corsExposeHeaders"))
                .corsMaxAge(settings.integer("corsMaxAge"))
                .corsPrefligthErrorStatus(settings.integer("corsPrefligthErrorStatus"))
                .corsBlockIfUnauthorized(settings.flag("corsBlockIfUnauthorized"))
                .corsDefaultOptionsMethodsHandlePreflight(settings.flag("corsDefaultOptionsMethodsHandlePreflight"))
                .build();
    }

    /** For tests: a part of the platform. */
    <T> T getInstance(final Class<T> type) {
        return injector.getInstance(type);
    }

    private void onClose(final String name, final AutoCloseable close) {
        started.push(new Step(name, close));
    }

    /** Stops in reverse order: first no more jobs begin, then the web server and the jobs end what is running, and the database connections close last. */
    @Override
    public synchronized void close() {
        while (!started.isEmpty()) {
            final Step step = started.pop();
            try {
                step.close().close();
            } catch (Exception | LinkageError e) {
                log.error("Could not stop: {}", step.name(), e);
            }
        }
    }
}
