# AGENTS.md — `judo-platform-services/judo-services-healthcheck-osgi/src/main/java/hu/blackbelt/judo/services/healthcheck`

Shared marker type of the healthcheck module. The package holds only the ready signal: the osgi `ApplicationListener` registers it, the jmx `StatusTracker` reads its events.

| File | Purpose |
| --- | --- |
| `JudoApplicationReady.java` | Empty marker interface `JudoApplicationReady`. The osgi package's application listener registers it once all monitored services are added. The jmx package's status tracker reads its service registration and unregistration events. |
