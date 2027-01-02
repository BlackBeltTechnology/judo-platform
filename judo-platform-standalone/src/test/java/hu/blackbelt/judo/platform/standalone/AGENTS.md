# hu.blackbelt.judo.platform.standalone (tests)

| File | Purpose |
|---|---|
| `ApplicationAssemblyTest.java` | Selection of jars, conflicts, accepted conflicts, second build. See change: standalone-guice-runtime. |
| `ComponentConfigurationsTest.java` | Blocks of RackInspect and ParkHere `feature.xml`, missing directory, loop names file. See change: JNG-6573. |
| `DatabaseConnectionTest.java` | Server that answers the encryption question of the PostgreSQL driver, then nothing: start fails after the attempts. See change: standalone-guice-runtime. |
| `FileStoreDirectoryTest.java` | Missing directory is created; read-only directory, or a file with its name, stops the start. See JNG-6587. |
| `FrontendsTest.java` | Built jars on a real Jetty: paths, redirect, cache, hidden files, index page. Expected answers recorded on Karaf. See JNG-6053. |
| `HealthServletTest.java` | Formats, tags, Keycloak missing or hanging. Expected JSON recorded on Karaf. See JNG-6063. |
| `MainTest.java` | Selection of the application jars, also through symbolic link. See change: standalone-guice-runtime. |
| `NorthwindTest.java` | Starts the Northwind jars, same as on Karaf, on embedded HSQLDB, realm synchronizer replaced: REST answer, stop during a request, occupied port, missing operation, script instead of Java, upload and download with directory and database (JNG-6520), health and index page (JNG-6063, JNG-6053), Excel export, servlet, configuration and transaction of component (JNG-6591). See change: standalone-guice-runtime. |
| `PlatformSettingsTest.java` | Reads `../judo-platform-config-templates`: every Karaf setting in exactly one group, same defaults. See change: standalone-guice-runtime. |
| `ScheduledJobsTest.java` | Repeat after failure, overlap, period, stop waits but not forever, invalid and past schedules. See change: JNG-6573. |
| `StartScriptTest.java` | Runs `bin/judo` with a "java" that prints its arguments: order of class path, options, links, spaces in path. See change: standalone-guice-runtime. |
