# AGENTS.md — `judo-platform-services/judo-services-persistence/src/main/java/hu/blackbelt/judo/services/persistence`

Liquibase schema and model-store startup for the persistence service. Holds the pre-hook, the version save tracker and the `PersistenceReady` and `SchemaIsReady` marker interfaces.

| File | Purpose |
| --- | --- |
| `LiquibaseModelDataSourcePrehook.java` | OSGi `PreHook` run per datasource. `prepare(DataSource)`: with `ignoreVersionCheck` only `executeModel`; else model-store changelog, then `executeModel` when no version exists, else async `checkModelIsIdentical` with retry. `classifyCompletion` gives `CheckOutcome`. `executeLiquibaseScript` swallows non-Liquibase exceptions in an empty catch. |
| `LiquibaseModelTrackerWithPrehook.java` | Abstract `AbstractModelTracker<LiquibaseModel>` subclass. `createPrehookConfiguration(...)` creates a `LiquibaseModelDataSourcePrehook` factory configuration. `removePrehookConfiguration(...)` deletes factory configs matching the PID, `PreHook.KEY_NAME` (dialect-name) and `pax.__createdBy`. A config `IOException` is only logged. |
| `LiquibaseVersionUpdate.java` | Static helpers: `executeModel(LiquibaseModel, Database)`, `executeModel(..., Connection)`, `executeModel(..., DataSource)` run the init changelog. `executeLiquibase(String, Liquibase, Database)` runs a caller-supplied Liquibase under `synchronized (database)`. Wraps `LiquibaseException` as `SQLException`. The DataSource overload synchronizes on the DataSource object. |
| `ModelStoreVersionSaveTracker.java` | `@Component` with a `ServiceTracker` over EMF models (`EsmModel`, `PsmModel`, `AsmModel` by default, or `trackedModelTypes`). `saveModel` serializes each resource with `getSaveOptions()` into `ModelStoreRepository`. A failed save only logs a warning, and the buffer as written so far (possibly empty) is still stored. |
| `PersistenceReady.java` | Empty marker interface `PersistenceReady`, no members. The component package registers it as a service. |
| `RetryUtil.java` | `createRetryRegistry(int, long, boolean)` builds a resilience4j `RetryRegistry`: exponential backoff or fixed wait, `failAfterMaxAttempts(true)`, retries only `IllegalStateException`. `registerLogEventHandlers(Retry)` logs error, retry, success and ignored-error events. |
| `SchemaIsReady.java` | Empty marker interface `SchemaIsReady`, no members. `schemaIsReady()` in `LiquibaseModelDataSourcePrehook` registers it with the datasource target property. |
