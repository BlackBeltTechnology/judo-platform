# AGENTS.md — `judo-services-dao-rdbms-osgi/.../osgi/component`

| File | Purpose |
|---|---|
| `ModifyStatementExecutorComponent.java` | `ModifyStatementExecutor` service per model. |
| `QueryFactoryComponent.java` | `QueryFactory` service per model, through `QueryModelLoadOrBuild` (`queryModelLoadOrBuild()`: models + digests, locator, no custom joins, mode, build supplier = the former `QueryFactory.builder()` build): restore path (`QueryFactory.restore`, getter iterators) used on OSGi too. Optional static `persistedQueryModel` reference (bind `setPersistedQueryModel(PersistedQueryModel, Map)` reads service props `asmDigest` / `measureDigest` / `expressionDigest`; unbind `unsetPersistedQueryModel`), `queryModelMode` property (`QUERY_MODEL_MODE`; `auto` / `load` / `build`; `load` failure = activation exception naming the reason). Tests `QueryFactoryComponentTest`. See change: persisted-query-model. |
| `RdbmsBuilderComponent.java` | `RdbmsBuilder` service per model. `zoneId` config: time zone of expressions, empty → JVM zone, logged at startup. See change: JNG-6485. |
| `RdbmsDaoComponent.java` | `DAO` service per model. |
| `RdbmsInstanceCollectorComponent.java` | `InstanceCollector` service per model. |
| `RdbmsResolverComponent.java` | `RdbmsResolver` service per model. |
| `SelectStatementExecutorComponent.java` | `SelectStatementExecutor` service per model. |
