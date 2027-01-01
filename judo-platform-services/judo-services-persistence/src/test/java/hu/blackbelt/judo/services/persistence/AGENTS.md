# AGENTS.md — `judo-platform-services/judo-services-persistence/src/test/java/hu/blackbelt/judo/services/persistence`

JUnit 5 tests for the persistence pre-hook failure classifier.

| File | Purpose |
| --- | --- |
| `LiquibaseModelDataSourcePrehookTest.java` | Tests `classifyCompletion` directly: `CHECK_COULD_NOT_RUN` for `Error` in the cause chain, `NO_COMPATIBLE_SCHEMA` for plain `IllegalStateException`, `READY` for null; a cyclic chain without `Error` terminates with `NO_COMPATIBLE_SCHEMA`. Asserts the two `*_MESSAGE` constant texts. |
