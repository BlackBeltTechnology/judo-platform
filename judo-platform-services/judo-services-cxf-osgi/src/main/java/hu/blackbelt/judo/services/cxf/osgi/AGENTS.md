# AGENTS.md — `judo-platform-services/judo-services-cxf-osgi/src/main/java/hu/blackbelt/judo/services/cxf/osgi`

OSGi activator of the CXF service layer. Creates per-model CXF configurations when an `AsmModel` appears; `component` holds its exception mapper, fault interceptor, body writer and request filter components; `CxfContext` and the exchange id interceptors come from `hu.blackbelt.jaxrs`.

| File | Purpose |
| --- | --- |
| `CxfActivator.java` | DS component `CxfActivator` with `Config` flags (`returnRuntimeExceptions`, `logException`, and others). `install(modelName)` skips `targetDatasourceModelName`. `uninstall` calls `removeInterceptors`, which passes `listConfigurations` straight to `Arrays.asList`; that throws a NullPointerException when nothing matches; the catch does not cover it. `AsmModelTracker` feeds `install`/`uninstall`. |
