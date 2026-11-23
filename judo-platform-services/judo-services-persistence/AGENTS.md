# AGENTS.md — `judo-platform-services/judo-services-persistence`

Persistence bundle: Liquibase model pre-hook, model store version tracker, retry registry.

| File | Purpose |
|---|---|
| `pom.xml` | Bundle build. `Import-Package` lists `hu.blackbelt.epsilon.runtime.execution.impl` without `resolution:=optional` (stopgap; comment `JNG-6446 stopgap`). Guard for the `epsilon-runtime` feature requirement. See change: rdbms-incremental-without-epsilon (stopgap). |
| `src/main/java/hu/blackbelt/judo/services/persistence/LiquibaseModelDataSourcePrehook.java` | Pax-JDBC `PreHook`: applies Liquibase model, stores version, registers `SchemaIsReady`; async compatibility check with retry. `whenComplete` sorts failure via package-private static `classifyCompletion(Throwable)` -> `CheckOutcome` (`READY`, `CHECK_COULD_NOT_RUN`, `NO_COMPATIBLE_SCHEMA`). First match wins: null -> ready; any `Error` in cause chain (cycle-safe) -> `RDBMS schema compatibility check could not run`; else `Could not find compatible schema model`. Retry unchanged (`IllegalStateException` only). See change: rdbms-incremental-without-epsilon (stopgap). |
| `src/test/java/hu/blackbelt/judo/services/persistence/LiquibaseModelDataSourcePrehookTest.java` | JUnit 5 unit test of `classifyCompletion` (TP-31): Error partitions, plain ISE, null, deep chain, cycle. 10 tests. See change: rdbms-incremental-without-epsilon (stopgap). |
