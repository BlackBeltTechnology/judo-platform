# AGENTS.md — `judo-platform-services/judo-services-datatypemanager-osgi/src/main/java/hu/blackbelt/judo/services/datatypemanager/osgi`

OSGi activator of the data type manager. Configures one `DefaultDataTypeManagerComponent` per `AsmModel`, except the model named by `targetDatasourceModelName`.

| File | Purpose |
| --- | --- |
| `DataTypeManagerActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>`. `Config.targetDatasourceModelName` (default `""`) is checked in `getPIDs`; a matching model gets no PIDs. `getAdditionalProperties` sets only `judo.model.name`. `checkArgument` rejects unknown PIDs. |
