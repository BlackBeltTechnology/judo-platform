# AGENTS.md — `judo-services-dao-rdbms-osgi/src/test/.../osgi`

| File | Purpose |
|---|---|
| `DaoActivatorQueryModelTest.java` | Both activators (parameterised): per-model `persistedQueryModel.target` filter (matches only its model, as an OSGi `Filter`), `queryModelMode` propagation (props entry and `Config`), `Config` default `auto`, A `load` / B `auto` through two activator configurations, no filter/mode on other components. 11 tests. See change: persisted-query-model. |

Sub-directory: `component/`.
