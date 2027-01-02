# standalone-application Specification

## Purpose

Runs a JUDO application in a plain Java process, on the Guice runtime of `judo-runtime-core`. The jars also run on Karaf. Module `judo-platform-standalone`. See JNG-6510.

## Requirements

### Requirement: Start order
The application SHALL open the HTTP port only after the schema, the Keycloak realm, all components, the operations and the initializer scripts are ready. If a step fails, it SHALL stop everything that was started, name the cause and end with exit code 1.

#### Scenario: Occupied port
- **WHEN** the HTTP port is in use
- **THEN** the process SHALL end with exit code 1 and the log SHALL name the port

#### Scenario: Operation without implementation
- **WHEN** an operation of the model has neither a Java implementation nor a script
- **THEN** the start SHALL fail and name the operation, unless `skipMissingSdkOperationsCheck` is true

#### Scenario: Database starts later
- **WHEN** PostgreSQL does not accept connections yet
- **THEN** the application SHALL try again as set by `databaseRetryMaxAttempts`, `databaseRetryWaitDuration` and `databaseRetryExponentialBackoff`

### Requirement: Static wiring
The application SHALL connect its components, operations and REST services with the Guice modules that the manifest header `Judo-Guice-Modules` of its jars names. These are generated when the application is built.

#### Scenario: Jar without generated modules
- **WHEN** a jar of the application has components for Karaf but no such header
- **THEN** the start SHALL fail and name the jar

#### Scenario: Missing service
- **WHEN** components need services that neither the platform nor the application provides
- **THEN** the start SHALL fail and name all these components and services

### Requirement: Settings of Karaf
The application SHALL read the `JUDO_PLATFORM_*` settings with the names and defaults of Karaf.

#### Scenario: Value that works only on Karaf
- **WHEN** a setting has a value that the standalone application cannot fulfil, for example `JUDO_PLATFORM_RDBMS_DB_XA=true`
- **THEN** the start SHALL fail and name all such settings

#### Scenario: Setting of a part of Karaf
- **WHEN** a setting configures only a part of Karaf, for example `JUDO_PLATFORM_BUNDLE_WATCHER`
- **THEN** it SHALL have no effect

### Requirement: File store
The file store SHALL work with the settings of Karaf: `JUDO_PLATFORM_FILESTORE` is `filesystem`, `rdbms` or `s3`, and another value SHALL be an error. Files, table and tokens SHALL be those of Karaf, so an application can switch in both directions.

#### Scenario: Upload and download
- **WHEN** a client gets an upload token from the application and posts a file to `/<model>/upload`
- **THEN** the token in the answer SHALL open the file at `/<model>/download`

#### Scenario: Directory that cannot be written
- **GIVEN** `JUDO_PLATFORM_FILESTORE=filesystem`, and a directory that the user of the process cannot write, for example because the container of Karaf created it as root
- **WHEN** the application starts
- **THEN** the start SHALL fail with a message that names the setting and the directory

### Requirement: Frontends
Jars of the application with the header `Web-ContextPath` SHALL be served on that path as on Karaf. Files that describe the jar (`META-INF`, `WEB-INF`) SHALL NOT be served. With `JUDO_PLATFORM_WEB_APPLICATION_INDEX`, which is on by default, `JUDO_PLATFORM_WEB_APPLICATION_INDEX_ROOT` (`/apps`) SHALL list the frontends.

#### Scenario: Frontend on the root path
- **WHEN** a jar of the application has `Web-ContextPath: /`
- **THEN** `/` SHALL answer with its `index.html`, and `/api` SHALL still be the REST API

#### Scenario: Same path twice
- **WHEN** two frontends have the same path
- **THEN** the start SHALL fail and name both

### Requirement: Health
`/system/health` SHALL answer with the checks, status codes and JSON of Karaf, in the formats `html`, `json` and `txt`. It SHALL NOT contain stack traces. Many requests SHALL NOT cause many requests to Keycloak.

#### Scenario: Keycloak is not available
- **WHEN** the application runs and Keycloak refuses connections
- **THEN** the status SHALL be 503 with `TEMPORARILY_UNAVAILABLE`

#### Scenario: Keycloak does not answer
- **WHEN** Keycloak does not answer within two seconds
- **THEN** the result SHALL be `WARN` with status 200, and `CRITICAL` with status 503 after five minutes

### Requirement: Excel export
Lists SHALL be exported to Excel with the same content as on Karaf. Timestamps SHALL be in the time zone of `JUDO_PLATFORM_DEFAULT_ZONE_ID`, or in the zone of the JVM without this setting. A value of `JUDO_PLATFORM_DEFAULT_EXPORTER` other than `jxls` SHALL turn the export off, as on Karaf.

#### Scenario: Time zone
- **WHEN** an order of 22:30 UTC is exported with the time zone `Asia/Tokyo`
- **THEN** the cell SHALL contain 07:30 of the next day

### Requirement: Component configurations
The application SHALL read the configurations of its components from `etc/<name>.cfg`, with the content of the `<config>` elements of Karaf and the same values for `${env:NAME:-default}`. A component that requires a configuration SHALL NOT start without one.

#### Scenario: Default of a variable
- **WHEN** a configuration contains `${env:NAME:-10}` and the variable is not set
- **THEN** the component gets `10`

### Requirement: Scheduled jobs
The application SHALL run its `Runnable` components by the schedule in their properties (`scheduler.expression`, or `scheduler.period` with `scheduler.times` and `scheduler.immediate`; `scheduler.concurrent`) at the times of the Karaf scheduler. Jobs SHALL NOT begin before the application is ready. An invalid schedule SHALL stop the start.

#### Scenario: Job takes longer than its period
- **WHEN** a job with `scheduler.concurrent=false` still runs at its next time
- **THEN** the next run begins when the current one ends

#### Scenario: Job fails
- **WHEN** a job throws an exception
- **THEN** it is logged and the job runs again at its next time

#### Scenario: Stop during a job
- **WHEN** the process gets SIGTERM while a job runs
- **THEN** no other job begins, and the database connections stay open until the job ends or `JUDO_PLATFORM_HTTP_STOP_TIMEOUT` is over

### Requirement: Email and messages
The application SHALL provide `EmailService`, `I18nService` and `EnumI18nService` to its components. The settings `JUDO_PLATFORM_MAIL_...` and `JUDO_PLATFORM_LOG_SMTP_SERVER...` SHALL have the meaning and defaults of Karaf.

#### Scenario: No mail server
- **WHEN** the application starts with the defaults and sends an email
- **THEN** the email is written to the log

#### Scenario: Mail server
- **WHEN** `JUDO_PLATFORM_MAIL_SMTP_HOST` is set
- **THEN** emails are sent to this server with the configured user

#### Scenario: Messages of the application
- **WHEN** a component registers a message interface with `I18nService` and declares it with `@Capability`
- **THEN** the other components get it by `@Reference`

### Requirement: Other services of Karaf
The application SHALL provide `HttpService` of Pax Web, `ConfigurationAdmin`, `UserTransaction` and `IdentityManagerReady` to its components, as far as they make sense without OSGi. A method that is not available SHALL throw an `UnsupportedOperationException` that names it.

#### Scenario: Servlet of the application
- **WHEN** a component registers a servlet on `/photos` with `HttpService` at its activation
- **THEN** the servlet SHALL answer on `/photos/...` as soon as the port is open

#### Scenario: Configuration read by its name
- **WHEN** a component calls `getConfiguration("photos")` of `ConfigurationAdmin`
- **THEN** it gets the properties of `etc/photos.cfg`, or none if the file does not exist

#### Scenario: Transaction of a job
- **WHEN** a job writes with DAOs between `begin` and `rollback` of `UserTransaction`
- **THEN** nothing SHALL be stored

### Requirement: Stop
On SIGTERM the application SHALL accept no more requests, wait up to `httpStopTimeout` seconds for the running ones, then stop the components and close the database connections.

#### Scenario: Request is running
- **WHEN** the stop begins while a request is running
- **THEN** the request SHALL get its answer

### Requirement: Distribution
The build SHALL produce an archive with the libraries of the platform, a start script, settings of the log and a Dockerfile. An application SHALL need only its own jars and the libraries that are not in the archive.

#### Scenario: Reflection into Java
- **WHEN** a library of the application reads a class of `java.lang`, `java.net`, `java.security` or `java.util` by reflection
- **THEN** it works as on Karaf

#### Scenario: Library in both directories
- **WHEN** the application brings another copy of a library of the platform
- **THEN** the classes of the platform library SHALL be used, on every machine

#### Scenario: Conflict of libraries
- **WHEN** jars of the application are put into the archive, and two jars contain different classes with the same name
- **THEN** the build SHALL stop and name the jars, unless the conflict was accepted

#### Scenario: Container with limited rights
- **WHEN** the image runs as another user than root, with a read-only file system and a writable `/tmp`
- **THEN** the application SHALL work, including reports

#### Scenario: Stop of the container
- **WHEN** the container gets SIGTERM
- **THEN** the application SHALL finish the running requests and stop

### Requirement: Jakarta applications
The application SHALL run jars that use `jakarta.ws.rs` and `jakarta.servlet`, the same ones that run on Karaf 4.5. The archive SHALL contain CXF 4 and Jetty 12.

#### Scenario: Northwind
- **WHEN** the jars of Northwind that are built for Karaf 4.5 are started
- **THEN** the REST API SHALL answer

#### Scenario: Redirect to a frontend
- **WHEN** a frontend is requested without the slash at the end
- **THEN** the answer SHALL be a redirect with the full address of the server
