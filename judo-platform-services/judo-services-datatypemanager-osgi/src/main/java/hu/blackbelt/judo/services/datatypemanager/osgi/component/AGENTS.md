# AGENTS.md — `judo-platform-services/judo-services-datatypemanager-osgi/src/main/java/hu/blackbelt/judo/services/datatypemanager/osgi/component`

DS component that registers the data type manager for each model.

| File | Purpose |
| --- | --- |
| `DefaultDataTypeManagerComponent.java` | Builds `DataTypeManager` from the `CoercerFactory` reference's `getExtendableCoercerInstance()` and registers it as `DataTypeManager`. `deactivate` swallows any exception from `unregister`. |
