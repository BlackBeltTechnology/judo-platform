# AGENTS.md — `judo-platform-services/judo-services-cxf-osgi/src/main/java/hu/blackbelt/judo/services/cxf/osgi/component`

OSGi DS components that register CXF providers (exception mappers, fault interceptor, body writer, request filter). Each registers its object with the component's properties.

| File | Purpose |
| --- | --- |
| `ClientExceptionMapperComponent.java` | Registers `ClientExceptionMapper` as `ExceptionMapper`. `@Designate` points to `FaultInterceptorComponent.Config`, and `activate` ignores its `Config` argument: `setLogException(true)` is hard-coded. |
| `FaultInterceptorComponent.java` | Registers `FaultInterceptor` as `Interceptor`; `Config.logException` (default false) goes to `setLogException`. `deactivate` swallows any exception from `unregister`. |
| `PayloadMessageBodyWriterComponent.java` | Registers `PayloadMessageBodyWriter` as `MessageBodyWriter`, built with optional `ObjectMapper` reference (`GREEDY`). `Config` has no attributes. |
| `RuntimeExceptionMapperComponent.java` | Registers `RuntimeExceptionMapper` as `ExceptionMapper` from `Config.returnRuntimeExceptions` and `Config.includeBusinessCause` (both default false). |
| `SetDefaultContentTypePreMatchContainerRequestFilterComponent.java` | Registers `SetDefaultContentTypePreMatchContainerRequestFilter` as `ContainerRequestFilter` with `Config.defaultRequestContentType` (default `application/json`). Its constant is misspelled `APPLICTION_JSON`. |
