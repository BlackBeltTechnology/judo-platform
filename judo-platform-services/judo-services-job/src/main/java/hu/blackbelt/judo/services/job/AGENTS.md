# AGENTS.md — `judo-platform-services/judo-services-job/src/main/java/hu/blackbelt/judo/services/job`

Runs model initializer scripts at startup and publishes a marker service when they finish.

| File | Purpose |
| --- | --- |
| `InitScriptExecutor.java` | Component `InitScriptExecutor`: runs each unbound, parameterless `EOperation` annotated `initializer` through `Dispatcher.callOperation`. `start` blocks on `process.get()`. An initializer throwing `RuntimeException` is logged and skipped, and `start` does not throw for it. `InitScriptsCompleted` is registered only when no initializer failed, with property `judo.model.name`. |
| `InitScriptsCompleted.java` | Empty marker interface with no members. `InitScriptExecutor` registers an anonymous implementation after all initializers succeed. |
