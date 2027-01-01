# AGENTS.md — `judo-platform-services/judo-services-dispatcher-osgi/src/main/java/hu/blackbelt/judo/services/dispatcher/osgi`

OSGi declarative services for the JUDO dispatcher: function and interceptor providers, validator providers, and the activators that configure the dispatcher PIDs per model.

| File | Purpose |
| --- | --- |
| `DefaultDispatcherFunctionProvider.java` | DS component implementing `DispatcherFunctionProvider`. `sdkOperations` is always empty (TODO), so SDK implementations are only `customImplementation` operations. `bindFunction` and `unbindFunction` throw `IllegalStateException` on unknown operation names. Registers `ScriptsReady` and `SdkOperationsReady` when complete; `skipMissingSdkOperationsCheck` registers the latter at activate. |
| `DefaultOperationCallInterceptorProvider.java` | DS component implementing `OperationCallInterceptorProvider`. Keeps `OperationCallInterceptor` instances in a `CopyOnWriteArrayList`, filled by `bindFunction` and `unbindFunction`. Property `judo.model.name` is mandatory; `activate` throws `IllegalArgumentException` without it. |
| `DefaultValidatorProvider.java` | DS component implementing `ValidatorProvider` with `addValidator`, `removeValidator`, `getInstance` and `getValidators`. `removeValidatorType` and `replaceValidator` throw `UnsupportedOperationException`. The tracker is filtered by the `AsmModel` name. |
| `DispatcherServiceActivator.java` | `TrackerBasedComponentConfigurator` giving PIDs per model. `getPIDs` drops the filestore PIDs that do not match the `filestore` type. `getAdditionalProperties` rejects unknown PIDs via `checkArgument`. A matching `targetDatasourceModelName` yields no PIDs. |
| `FunctionTracker.java` | `ServiceTracker<Function, Function>` binds `Function` services by `judo.model.name` and `operation.name` (`<model>.*`). `script` is read as a string flag. `addingService` warns on null `operation.name` but still calls bind with it. |
| `OperationCallInterceptorTracker.java` | `ServiceTracker<OperationCallInterceptor, OperationCallInterceptor>` binds interceptors whose `judo.model.name` equals the model name. `modifiedService` only delegates to super. |
| `ThreadContextActivator.java` | Configurator supplying `debugThreadFork` and `inheritableContext` to `DefaultContextComponent` per model. Config `targetDatasourceModelName` suppresses the PID for the matching model name. |
| `TransientSequenceActivator.java` | Configurator supplying `start` and `increment` of `InMemorySequenceComponent` per model from the component props. A matching `targetDatasourceModelName` yields no PID. |
| `ValidatorTracker.java` | `ServiceTracker<Validator, Validator>` forwards `Validator` services with matching `judo.model.name` to the bind and unbind callbacks. `removedService` always calls unbind. |
