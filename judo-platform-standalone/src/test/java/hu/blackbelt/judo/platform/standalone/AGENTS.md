# hu.blackbelt.judo.platform.standalone (tests)

| File | Purpose |
|---|---|
| `MainTest.java` | Selection of the application jars, also through symbolic link. |
| `NorthwindTest.java` | Starts the Northwind jars, same as on Karaf, on embedded HSQLDB, realm synchronizer replaced: REST answer, stop during a request, occupied port, missing operation, script instead of Java. |
| `PlatformSettingsTest.java` | Reads `../judo-platform-config-templates`: every Karaf setting in exactly one group, same defaults. |
