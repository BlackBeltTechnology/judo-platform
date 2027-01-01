# AGENTS.md — `judo-platform-services/judo-services-security-cxf-osgi/src/main/java/hu/blackbelt/judo/services/security/cxf/osgi`

CXF security wiring for `AsmModel` datasources: OSGi activator that enables the authorizing interceptor and registers CORS filters per model.

| File | Purpose |
| --- | --- |
| `CxfSecurityActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>` with `Config` (CORS options, `targetDatasourceModelName`). `getPIDs` drops the interceptor PID for the target datasource. `registerCustomServices` registers a `CrossOriginResourceSharingFilter` per model. `cors_allowCredentials` reuses the label "CORS allow headers". `getPIDs` uses `config` without a null check. |
