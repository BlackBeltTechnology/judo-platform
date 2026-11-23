# AGENTS.md — `judo-platform-services/judo-services-persistence`

Persistence bundle: Liquibase model pre-hook, model store version tracker, retry registry.

| File | Purpose |
|---|---|
| `pom.xml` | Bundle build. No `hu.blackbelt.epsilon.*` import (stopgap mandatory import reverted; check is Java). See change: rdbms-incremental-without-epsilon. |
| `src/main/java/hu/blackbelt/judo/services/persistence/LiquibaseModelDataSourcePrehook.java` | Pax-JDBC `PreHook`: applies Liquibase model, stores version, registers `SchemaIsReady`; async compatibility check with retry. `whenComplete` sorts failure via package-private static `classifyCompletion(Throwable)` -> `CheckOutcome` (`READY`, `CHECK_COULD_NOT_RUN`, `NO_COMPATIBLE_SCHEMA`). First match wins: null -> ready; any `Error` in cause chain (cycle-safe) -> `RDBMS schema compatibility check could not run`; else `Could not find compatible schema model`. Retry unchanged (`IllegalStateException` only). See change: rdbms-incremental-without-epsilon. |
| `src/test/java/hu/blackbelt/judo/services/persistence/LiquibaseModelDataSourcePrehookTest.java` | JUnit 5 unit test of `classifyCompletion` (TP-31): Error partitions, plain ISE, null, deep chain, cycle. 10 tests. See change: rdbms-incremental-without-epsilon. |
