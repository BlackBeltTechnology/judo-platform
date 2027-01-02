# AGENTS.md — `judo-platform-services/judo-services-transaction-api/src/main/java/hu/blackbelt/judo/services/transaction/api`

API for managed datasource wrapping: the `ManagedDatasourceFactory` interface and its `loopback` implementation.

| File | Purpose |
| --- | --- |
| `LoopbackDatasourceFactory.java` | `@Component` with `provider=loopback`, implements `ManagedDatasourceFactory`. `create` returns the given DataSource unchanged and ignores `name`. The `@Slf4j` logger is declared but never used. |
| `ManagedDatasourceFactory.java` | Interface with one method, `create(DataSource, String name)`, which returns the DataSource to use. The file states no contract for the returned value. |
