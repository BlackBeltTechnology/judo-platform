# hu.blackbelt.judo.platform.standalone (tests)

| File | Purpose |
|---|---|
| `DatabaseConnectionTest.java` | Server that answers the encryption question of the PostgreSQL driver, then nothing: start fails after the attempts. See change: standalone-guice-runtime. |
| `MainTest.java` | Selection of the application jars, also through symbolic link. See change: standalone-guice-runtime. |
| `NorthwindTest.java` | Starts the Northwind jars, same as on Karaf, on embedded HSQLDB, realm synchronizer replaced: REST answer, stop during a request, occupied port, missing operation, script instead of Java, upload and download with directory and database (JNG-6520). See change: standalone-guice-runtime. |
| `PlatformSettingsTest.java` | Reads `../judo-platform-config-templates`: every Karaf setting in exactly one group, same defaults. See change: standalone-guice-runtime. |
