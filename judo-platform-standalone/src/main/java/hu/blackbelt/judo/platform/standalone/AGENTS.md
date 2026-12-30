# hu.blackbelt.judo.platform.standalone

Runs application jars on the Guice runtime, without Karaf. Same jars run on Karaf. Wiring generated at build time (`Judo-Guice-Modules` header), no OSGi at runtime. See JNG-6510.

| File | Purpose |
|---|---|
| `DatabaseConnection.java` | Waits for PostgreSQL before the injector exists (`databaseRetry*`, backoff 1.5 as Karaf, at most 60 s). Each attempt ends after 10 s without answer. See change: standalone-guice-runtime. |
| `Frontends.java` | Application jars with `Web-ContextPath` header → static files by Jetty `DefaultServlet`, as Karaf. `META-INF`, `WEB-INF` never served. Same path twice is an error. Index page `/apps`: files from sources of `judo-services-application-index` (pom resources), its jar has old libraries inside. See JNG-6053. |
| `HealthCheck.java` | Checks and messages of Karaf. Keycloak ping: timeout 2 s → `WARN`, after 5 min `CRITICAL`; one ping at a time, results kept 2 s, because path is public. See JNG-6063. |
| `HealthServlet.java` | `/system/health` with `tags`, `format` (`html`, `json`, `txt`). JSON equal to Karaf, but no stack trace. Unknown tag → `OK` without results, as Karaf. See JNG-6063. |
| `Main.java` | Entry point `Main <home>`: `app/` jars of the application, `lib/` libraries, optional `etc/judo.properties`. Start failure → `halt(1)`. SIGTERM → `StandaloneApplication.close()`. `jarsIn(directory)` compares real paths, not URL text (`file:/` and `file:///`). See change: standalone-guice-runtime. |
| `ModelHeader.java` | Model names from the manifest header `Judo-Models`. See change: standalone-guice-runtime. |
| `PlatformSettings.java` | `JUDO_PLATFORM_*` settings of Karaf. Groups: `DEFAULTS`, `POOL` supported; `FIXED` other value is error; `REJECTED`; `NOT_AVAILABLE` service missing here; `WITHOUT_EFFECT` parts of Karaf. `PlatformSettingsTest` compares with the Karaf templates: new Karaf setting has to be added to one group. Own: `modelName`, `httpPort`, `httpStopTimeout`. See change: standalone-guice-runtime. |
| `ScriptOperations.java` | Script operations from `model/<name>-script2operation.jar` in model jar. Class name → operation as `Script2JavaGenerator` (`AsmUtils.safeName`, capital letter). Sets services with setters of `AbstractGeneratedScript`. `close()` removes temporary jar. See change: standalone-guice-runtime. |
| `StandaloneApplication.java` | Start order: settings, database, models, `ApplicationModule` + scripts, injector (schema check, then Keycloak realm), components, operations + check, interceptors, initializer scripts, REST, port. Failure → stop everything, throw cause. `close()` reverse order. Interceptor of another `judo.model.name` → warning, not called. `generated(binder)`: empty sets for applications without operations or REST. File store: `JudoFileStoreModule`, unknown type is an error (JNG-6520). See change: standalone-guice-runtime. |
