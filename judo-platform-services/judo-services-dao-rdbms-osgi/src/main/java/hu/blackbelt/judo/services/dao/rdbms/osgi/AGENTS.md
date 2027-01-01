# AGENTS.md — `judo-services-dao-rdbms-osgi/.../osgi`

DAO activators: tracker configurators creating the component configurations of a model.

| File | Purpose |
|---|---|
| `RdbmsDaoActivator.java` | Configurator over `DataSource` services (`dao.datasource.name`). `Config` has `queryModelMode` (`auto` default). `PIDS` entry of `QueryFactoryComponent` names `queryModelMode`; `getAdditionalProperties` adds `persistedQueryModel.target` = `(name=<model>)` and `queryModelMode` from `Config`. `RdbmsBuilderComponent` gets `zoneId`. Tests `DaoActivatorQueryModelTest`. See change: persisted-query-model. |
| `SingleDatasourceRdbmsDaoActivator.java` | Same over `AsmModel` services; `targetDatasourceModelName` model (the datasource model) gets no components. Same `queryModelMode` / `persistedQueryModel.target` handling for `QueryFactoryComponent`, same `zoneId` for `RdbmsBuilderComponent`. Mode is per activator configuration, not per model. See change: persisted-query-model. |

Sub-directory: `component/`.
