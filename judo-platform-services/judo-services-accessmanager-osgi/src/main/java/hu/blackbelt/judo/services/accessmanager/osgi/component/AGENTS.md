# AGENTS.md — `judo-platform-services/judo-services-accessmanager-osgi/src/main/java/hu/blackbelt/judo/services/accessmanager/osgi/component`

OSGi DS components of the access manager service, created per model by `AccessManagerServiceActivator`, plus the interceptor tracker used by the provider component.

| File | Purpose |
| --- | --- |
| `AuthenticationInterceptorTracker.java` | `ServiceTracker` for `AuthenticationInterceptor` filtered on `judo.model.name`; `bind` runs on add, `unbind` on remove. Its log message on a model name mismatch says `OperationCallInterceptor`, not `AuthenticationInterceptor`. The constructor takes the model name as a raw string inside the LDAP filter. |
| `DefaultAccessManagerComponent.java` | DS component that registers an `AccessManager` built from the `AsmModel` and `AuthenticationInterceptorProvider` references (both `GREEDY`). `deactivate` swallows any exception from `unregister`. `BundleContext` import and `@Slf4j` are unused. |
| `DefaultAuthInterceptorProvider.java` | DS component implementing `AuthenticationInterceptorProvider`; keeps interceptors in a `CopyOnWriteArrayList` fed by the tracker. `activate` throws if `judo.model.name` is missing. `JUDO_MODEL_NAME` duplicates the private constant in `AuthenticationInterceptorTracker`. |
