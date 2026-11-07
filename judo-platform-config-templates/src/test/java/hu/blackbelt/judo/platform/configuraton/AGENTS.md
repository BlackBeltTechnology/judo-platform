# AGENTS.md — `judo-platform-config-templates/src/test/.../configuraton`

| File | Purpose |
|---|---|
| `PlatformTemplatedConfigSetTest.java` | Pax Exam (JUnit 4) test of the templated config set. Guava bundle bumped to 30.0 (mapper imports `[30,31)`); the module surefire now uses the JUnit 4 provider, so the test really runs (it ran nothing before). New: `queryModelMode` defaults to `auto` in both DAO activators, is set from the config set variable. 3 tests. See change: persisted-query-model. |
