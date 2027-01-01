# AGENTS.md — `judo-platform-services/judo-services-simple-function-dispatcher/src/main/java/hu/blackbelt/judo/services/simple/function/dispatcher`

OSGi dispatcher for the `simple` target: tracks `AsmModel` and `Function` services and maps them to model operations by naming convention.

| File | Purpose |
| --- | --- |
| `AsmModelTracker.java` | Public `ServiceTracker<AsmModel, AsmModel>`, package-private constructor. `addingService` calls `bindAsmModel`, `removedService` calls `unbindAsmModel`. `modifiedService` only calls super. |
| `FunctionTracker.java` | Public `ServiceTracker<Function, Function>` over every `Function` service. `addingService` calls `bindFunction`, `removedService` calls `unbindFunction`. Functions whose class name matches no operation stay in `functions` but get no operation mapping. |
| `NameingConventioBasedDispatcherImpl.java` | `Dispatcher` service. Maps `EOperation`s to functions named `simple.<package>.<class>.<Operation>`. `callOperation` rejects any `__target` other than `simple` with IllegalArgumentException, and throws UnsupportedOperationException when no function is bound. `coerce` overloads throw `UnsupportedOperationException`. |
