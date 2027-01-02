# AGENTS.md — `judo-platform-services/judo-services-export-jxls-osgi/src/main/java/hu/blackbelt/judo/services/export/jxls/osgi/component`

OSGi declarative service that creates the JXLS export and registers it as `Export`.

| File | Purpose |
| --- | --- |
| `DefaultJxlsExportComponent.java` | DS component creating `JxlsExport` with `PlatformTimeZone.resolve(zoneId)` and registering it as `Export`. `Config` has only `zoneId`, default empty. `deactivate` swallows `unregister()` exceptions with an empty catch. |
