# AGENTS.md — `judo-services-healthcheck-osgi/src/test/.../healthcheck/osgi`

| File | Purpose |
|---|---|
| `HealthCheckActivatorTest.java` | Six health check configurations per model, created once, for every order of DEPLOY event, `AsmModel` service and activator start; removed on UNDEPLOY and on stop. `BundleContext` and `ConfigurationAdmin` are Mockito mocks. See change: JNG-6575. |
