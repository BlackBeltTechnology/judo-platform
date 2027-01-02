# JUDO standalone application

Runs a JUDO application in one Java process, without Karaf. It needs Java 21.

| Directory | Content |
|---|---|
| `app` | jars of the application, and its libraries that are not in `lib` |
| `lib` | libraries of the platform |
| `etc` | `judo.properties` (optional settings), `<name>.cfg` (configurations of components), `logback.xml` (log) |
| `bin` | `judo`, the start script |

## Start

1. Copy the jars of the application (model, internal, REST, custom code, frontends) and the libraries they need to `app`. They have to be built with the Guice generators: a jar with generated code has the header `Judo-Guice-Modules` in its manifest.

   With all runtime dependencies of the application in one directory, this command copies the right ones. It stops if two jars contain different classes with the same name. Exclude one of these jars, or add the artifact id of one of them as the last argument (`a,b`) to accept it:

   ```bash
   java -cp 'lib/*' hu.blackbelt.judo.platform.standalone.ApplicationAssembly . <directory>
   ```
2. Set the variables `JUDO_PLATFORM_...`. They have the names and defaults of Karaf. A setting that works only on Karaf ends the start with a message.
3. Run `bin/judo`. It stays in the foreground and logs to the standard output.

The application is ready when the log contains `is ready on port`, and `/system/health` answers with 200. Exit code 1 means that it did not start.

| Variable | Default | |
|---|---|---|
| `JUDO_PLATFORM_HTTP_PORT` | `8181` | |
| `JUDO_PLATFORM_HTTP_STOP_TIMEOUT` | `10` | seconds for running requests and jobs after SIGTERM |
| `JUDO_LOG_LEVEL` | `INFO` | |
| `JAVA_OPTS`, `EXTRA_JAVA_OPTS` | | options of Java, for example `-Xmx1g`. Without them the heap can use 70% of the memory of the container. |

## Components and jobs

A component with a configuration gets it from `etc/<name>.cfg`. The content is that of `<config name="<name>">` in the `feature.xml` of Karaf, also with `${env:NAME:-default}`. Encoding: UTF-8. A component that requires a configuration does not start without the file.

A component that provides `Runnable` is a job if it has a schedule in its properties. The properties are those of the Karaf scheduler:

```properties
scheduler.expression=0 0/5 * * * ?
scheduler.concurrent=false
```

- Instead of an expression: `scheduler.period` (seconds), with `scheduler.times` and `scheduler.immediate`.
- Jobs begin when the application is ready. An invalid schedule stops the start.
- With several instances each one runs all jobs, as with the `SingleInstanceSchedulerActivator` of the applications on Karaf. A job store in the database is not supported.
- Leave out the configurations of `SingleInstanceSchedulerActivator` and `RdbmsBasedSchedulerActivator`: they configure the scheduler of Karaf.

Emails: without `JUDO_PLATFORM_MAIL_SMTP_HOST` they are written to the log, as on Karaf. The settings `JUDO_PLATFORM_MAIL_SMTP_...` are those of Karaf.

Other services of Karaf that components can use with `@Reference`:

- `org.ops4j.pax.web.service.http.HttpService`: `registerServlet` at the activation, `unregister` at the deactivation, for servlets of the application. A servlet cannot be removed while the application runs.
- `org.osgi.service.cm.ConfigurationAdmin`: `getConfiguration(name)` reads `etc/<name>.cfg`. Nothing can be changed.
- `javax.transaction.UserTransaction`: for components that begin transactions themselves, for example jobs. The calls of the DAOs belong to the transaction. On Karaf they do not, there a rollback undoes nothing.

## Docker

`docker build -t my-application .` in this directory.

- The process runs as user 1000 and writes only to `/tmp`. With `JUDO_PLATFORM_FILESTORE=filesystem` mount a volume that this user can write, and set `JUDO_PLATFORM_FILESTORE_DIRECTORY` to it. Without write access the start fails. Files of a Karaf container belong to root: change their owner once with `chown -R 1000:1000 <directory>`. Karaf can still use them.
- The embedded database is lost with the container. Use `JUDO_PLATFORM_RDBMS_DIALECT=postgresql`.
- `docker stop` kills the process after 10 seconds. Give it more time than `JUDO_PLATFORM_HTTP_STOP_TIMEOUT`, for example `docker stop -t 20`.

## Switch from Karaf

The database, the files and Keycloak stay as they are, and the application can go back to Karaf. The steps are in the administrator guide of JUDO, page "Standalone application".
