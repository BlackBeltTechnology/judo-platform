# AGENTS.md — `judo-platform-services/judo-services-security-cxf-osgi/src/main/java/hu/blackbelt/judo/services/security/cxf/osgi/component`

OSGi component that exposes the judo authorizing interceptor as a CXF `Interceptor` service.

| File | Purpose |
| --- | --- |
| `JudoAuthorizingInterceptorComponent.java` | `@Reference(GREEDY)` on `AsmModel`. `activate` builds `JudoAuthorizingInterceptor` and registers it as `Interceptor` with the component properties. `deactivate` unregisters it and swallows all exceptions in an empty catch. |
