# AGENTS.md — `judo-platform-services/judo-services-simple-function-dispatcher/src/test/java/hu/blackbelt/judo/services/simple/function/dispatcher`

Unit test for the naming-convention dispatcher.

| File | Purpose |
| --- | --- |
| `NameingConventioBasedDispatcherImplTest.java` | Test `testCalculate` binds two mocked `AsmModel`s built by `createTraceResourceSet`. It checks map sizes after `bindFunction` and `unbindFunction`, and the `callOperation` results for `Operation1` and `Operation3`. Uses deprecated `initMocks`. |
