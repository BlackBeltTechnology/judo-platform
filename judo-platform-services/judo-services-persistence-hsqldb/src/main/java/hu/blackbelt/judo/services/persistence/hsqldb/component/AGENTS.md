# AGENTS.md — `judo-platform-services/judo-services-persistence-hsqldb/src/main/java/hu/blackbelt/judo/services/persistence/hsqldb/component`

OSGi components that each register one HSQLDB persistence service (dialect, mapper factory, parameter mapper, sequence, readiness marker).

| File | Purpose |
| --- | --- |
| `HsqldbDialectComponent.java` | Registers `HsqldbDialect` as `Dialect` with the component properties. The `properties` dictionary built in `activate` is never used. `deactivate` swallows every exception. |
| `HsqldbMapperFactoryComponent.java` | Registers `HsqldbMapperFactory` as `MapperFactory`. `deactivate` unregisters and swallows every exception with an empty `catch`. |
| `HsqldbPersistenceIsReadyRegistratorComponent.java` | Registers an anonymous `PersistenceReady` in `activate` and unregisters it in `deactivate`. The `SchemaIsReady` reference is declared but never read. |
| `HsqldbRdbmsParameterMapperComponent.java` | Builds `HsqldbRdbmsParameterMapper` from `DataTypeManager.getCoercer()`, `RdbmsModel` and `IdentifierProvider`, and registers it as `RdbmsParameterMapper`. `deactivate` swallows every exception. |
| `HsqldbSequenceComponent.java` | Builds `HsqldbRdbmsSequence` from `DataSource` and `Config` (`start`, `increment`, `createIfNotExists`), and registers it as `Sequence` with type `rdbms`. `deactivate` swallows every exception. |
