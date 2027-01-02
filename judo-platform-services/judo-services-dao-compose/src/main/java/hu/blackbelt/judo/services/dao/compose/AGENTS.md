# AGENTS.md — `judo-platform-services/judo-services-dao-compose/src/main/java/hu/blackbelt/judo/services/dao/compose`

Configurators that create the composite RDBMS DAO for each datasource or model. `component` holds the DS component they configure.

| File | Purpose |
| --- | --- |
| `RdbmsCompositeDaoActivator.java` | `TrackerBasedComponentConfigurator<DataSource>` for `javax.sql.DataSource`. Always returns the `UserManagerdWrapperDaoComponent` PID. Target key is `dao.datasource.name`. `Config.userManagerEnabled` (default true) goes to the component properties. |
| `SingleDatasourceRdbmsCompositeDaoActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>` for `AsmModel`. Returns no PID when the model name equals `Config.targetDatasourceModelName`, otherwise the same PID. Target key is `name` (`ASM_MODEL_NAME`). Same component properties as the datasource variant. |
