# AGENTS.md — `judo-platform-services/judo-services-persistence/src/main/java/hu/blackbelt/judo/services/persistence/component`

OSGi component that registers the `PersistenceReady` service for a datasource.

| File | Purpose |
| --- | --- |
| `SingleDatasourcePersistenceReadyComponent.java` | `@Reference(GREEDY)` on `PersistenceReady`. `activate` registers a `PersistenceReady` service with the target-name property copied from the component properties. `deactivate` unregisters it and swallows any exception in an empty catch. |
