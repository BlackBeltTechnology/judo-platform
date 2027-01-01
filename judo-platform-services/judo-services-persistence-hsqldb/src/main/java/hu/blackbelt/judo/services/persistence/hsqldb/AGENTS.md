# AGENTS.md — `judo-platform-services/judo-services-persistence-hsqldb/src/main/java/hu/blackbelt/judo/services/persistence/hsqldb`

HSQLDB persistence wiring: per-model activators, Liquibase trackers and managed DataSource registration.

| File | Purpose |
| --- | --- |
| `HsqldbComponentActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>` for the rdbms mapper, dialect and mapper-factory components. Sets `dataTypeManager.target` and `rdbmsModel.target`. Stores `props` and never reads it. The dialect and mapper-factory branches are identical. |
| `HsqldbSequenceActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>` for `HsqldbSequenceComponent`. Copies `start`, `increment` and `createIfNotExists` from `sequence_start`, `sequence_increment` and `createIfNotExists` (defaults 1, 1, true). Sets `dataSource.target` to a `DAO_DATASOURCE_NAME` filter on `targetDatasourceModelName`, or on the model name when that is blank. |
| `LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker.java` | Extends `LiquibaseModelTrackerWithPrehook`. `install` writes an `HsqldbServer` factory config with `portNumber` (starts 30000, `++` per install, never freed), then a prehook config. An `IOException` in the server config is logged as `Invalid datasource name`, and install continues. |
| `ModelDataSourceHsqldbInitTracker.java` | Tracks `DataSource` services by target name. `install` calls `addDatasources` (registers a managed `DataSource`) and creates the `HsqldbPersistenceIsReadyRegistratorComponent` config. `removeDatasources` dereferences a null registration if the model is unknown. `deactivate` only closes the tracker. |
