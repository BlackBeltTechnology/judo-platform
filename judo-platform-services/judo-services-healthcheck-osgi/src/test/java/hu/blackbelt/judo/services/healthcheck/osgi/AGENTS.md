# AGENTS.md — `judo-services-healthcheck-osgi/src/test/.../healthcheck/osgi`

| File | Purpose |
|---|---|
| `HealthCheckActivatorTest.java` | Six health check configurations per model, created once, for every order of DEPLOY event, model service and activator start; removed when last model service is gone, on UNDEPLOY without model service, and on stop. Late UNDEPLOY keeps checks of new deployment. `BundleContext` and `ConfigurationAdmin` are Mockito mocks. See change: JNG-6575. |
