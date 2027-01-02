# AGENTS.md — `judo-platform-services/judo-services-export-jxls-osgi/src/main/java/hu/blackbelt/judo/services/export/jxls/osgi`

OSGi activator for the JXLS export service. It supplies the export component PID per model.

| File | Purpose |
| --- | --- |
| `JxlsExportServiceActivator.java` | `TrackerBasedComponentConfigurator` supplying PID `DefaultJxlsExportComponent` to every model. `getPIDs` ignores the stored `config` and `props`. `getAdditionalProperties` rejects other PIDs via `checkArgument`. |
