# AGENTS.md — `judo-platform-config-templates/src/test/.../configuraton`

| File | Purpose |
|---|---|
| `IsDictionaryContaining.java` | Hamcrest `TypeSafeMatcher` over `java.util.Dictionary`, for OSGi configuration properties. Static `hasEntry`, `hasKey`, `hasValue`, each with plain values or matchers. One matching entry is enough. |
| `PlatformTemplatedConfigSetTest.java` | Pax Exam (JUnit 4) test of the templated config set. Guava bundle bumped to 30.0 (mapper imports `[30,31)`); the module surefire now uses the JUnit 4 provider, so the test really runs (it ran nothing before). New: `queryModelMode` defaults to `auto` in both DAO activators, is set from the config set variable. `rdbmsDbPool`: hikari default, `none`, unknown value gives no database config. Same for unknown `managedDatasourceFactory`. JAXB bundles are `jakarta` ones, versions of Karaf 4.5. Index page and Hikari pool name; each condition `.xml` has its `.template`. See change: persisted-query-model, JNG-6538, JNG-6539, JNG-6540, JNG-6556, karaf45-jakarta-runtime. |
| `Satisfied.java` | Static `inTime(Callable<Boolean>, int timeoutInSecs)` polls every 50 ms until the condition is true; returns false on timeout. An exception in the condition becomes `AssertionError` with its message only. |
| `TimeoutMatcherAssert.java` | Static `assertThatWithinSeconds`: polls a `Callable` through `Satisfied.inTime` until the Hamcrest matcher accepts, else throws `AssertionError` with expected and actual. Calls the `Callable` once more for the message. The `(String, boolean)` overload does not wait. |
