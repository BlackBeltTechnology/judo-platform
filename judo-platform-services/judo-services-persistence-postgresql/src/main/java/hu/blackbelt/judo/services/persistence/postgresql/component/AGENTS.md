# AGENTS.md — `judo-platform-services/judo-services-persistence-postgresql/src/main/java/hu/blackbelt/judo/services/persistence/postgresql/component`

OSGi components that each register one PostgreSQL persistence service (dialect, mapper factory, parameter mapper, sequence, readiness marker).

| File | Purpose |
| --- | --- |
| `PostgresqlDialectComponent.java` | Registers `PostgresqlDialect` as `Dialect` with the component properties. The `properties` dictionary built in `activate` is never used. `deactivate` swallows every exception. |
| `PostgresqlMapperFactoryComponent.java` | Registers `PostgresqlMapperFactory` as `MapperFactory`. `deactivate` unregisters and swallows every exception. |
| `PostgresqlPersistenceIsReadyRegistratorComponent.java` | Registers an anonymous `PersistenceReady` in `activate` and unregisters it in `deactivate`. The `SchemaIsReady` reference is declared but never read. |
| `PostgresqlRdbmsParameterMapperComponent.java` | Builds `PostgresqlRdbmsParameterMapper` from `DataTypeManager`, `RdbmsModel` and `IdentifierProvider`, and registers it as `RdbmsParameterMapper`. `deactivate` swallows every exception. |
| `PostgresqlSequenceComponent.java` | Builds `PostgresqlRdbmsSequence` from `DataSource` and `Config` (`start`, `increment`, `createIfNotExists`), and registers it as `Sequence` with `TYPE` `rdbms`. `deactivate` swallows every exception. |
