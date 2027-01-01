# AGENTS.md — `judo-platform-services/judo-services-healthcheck-osgi/src/main/java/org/apache/felix/hc/core/impl/servlet`

Holds one disabled copy of the health check servlet. Nothing in this directory compiles.

| File | Purpose |
| --- | --- |
| `HealthCheckExecutorServletOverrided.java.notworking` | Copy of `HealthCheckExecutorServlet` that extends it and uses `javax.servlet` and `org.osgi.service.http`. The `.notworking` suffix keeps it out of the build. `activateOverrided` duplicates the parent `activate`. |
