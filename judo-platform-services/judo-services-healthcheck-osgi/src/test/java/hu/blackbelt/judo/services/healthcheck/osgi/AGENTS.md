# AGENTS.md — `judo-services-healthcheck-osgi/src/test/.../healthcheck/osgi`

| File | Purpose |
|---|---|
| `ApplicationListenerTest.java` | `JudoApplicationReady` is registered once, exactly while all monitored services are there, also when they arrive on several threads. Calls the tracker directly, `BundleContext` is Mockito mock. See change: JNG-6580. |
| `HealthCheckActivatorTest.java` | Six health check configurations per model, created once, for every order of DEPLOY event, model service and activator start; removed when last model service is gone, on UNDEPLOY without model service, and on stop. Late UNDEPLOY keeps checks of new deployment. `BundleContext` and `ConfigurationAdmin` are Mockito mocks. See change: JNG-6575. |
