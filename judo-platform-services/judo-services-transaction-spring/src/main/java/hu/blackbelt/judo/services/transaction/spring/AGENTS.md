# AGENTS.md — `judo-platform-services/judo-services-transaction-spring/src/main/java/hu/blackbelt/judo/services/transaction/spring`

Spring transaction wiring: registers one `PlatformTransactionManager` per DAO datasource model.

| File | Purpose |
| --- | --- |
| `ManagedDAODataSourceToPlatformTransactionManagerTracker.java` | `@Component` tracking `DataSource` services with `dao.datasource.name`. Registers a `DataSourceTransactionManager` as `PlatformTransactionManager` with `judo.model.name`. `addDataSourceTransactionManager` overwrites the map entry without unregistering the old service. `removeDataSourceTransactionManager` NPEs when no registration exists for the name. |
