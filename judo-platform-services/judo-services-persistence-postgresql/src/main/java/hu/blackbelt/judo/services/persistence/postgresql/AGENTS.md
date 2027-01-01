# AGENTS.md — `judo-platform-services/judo-services-persistence-postgresql/src/main/java/hu/blackbelt/judo/services/persistence/postgresql`

PostgreSQL persistence wiring: connection retry, Liquibase trackers, managed DataSource registration and per-model activators.

| File | Purpose |
| --- | --- |
| `LiquibaseModelToPostgresqlDatabaseServiceTracker.java` | Extends `LiquibaseModelTrackerWithPrehook`. `install` retries `testConnection` with `url`, `user` and `password` from the properties, then writes the prehook and `org.ops4j.datasource` configs. A failed retry is only logged. `portNumber` is incremented but never read. |
| `ModelDataSourcePostgresqlInitTracker.java` | Tracks `DataSource` services by target name. `install` runs `liquibase/postgresql-init-changelog.xml`, then registers a managed `DataSource` and a readiness config. SQL and Liquibase errors are only logged, and nothing is registered. `removeDatasources` dereferences a null registration. |
| `PostgresqlComponentActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>` for the rdbms mapper, dialect and mapper-factory components. Sets `dataTypeManager.target` and `rdbmsModel.target`. Stores `props` and never reads it. |
| `PostgresqlConnectionTester.java` | Static `testConnection(url, user, password)` opens and closes one JDBC connection. Any exception is rethrown as `ConnectException`. The unused `org.postgresql.Driver` instance is created first. |
| `PostgresqlSequenceActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>` for `PostgresqlSequenceComponent`. Copies `sequence_start`, `sequence_increment` and `createIfNotExists` (defaults 1, 1, true). Sets `dataSource.target` from `DAO_DATASOURCE_NAME`. |
| `RetryUtil.java` | `createRetryRegistry(maxAttempts, waitDuration, exponentialBackoff)` builds a resilience4j `RetryRegistry` that retries only `ConnectException`. `registerLogEventHandlers` logs retry events. `waitDuration` is used only when backoff is off. |
