# AGENTS.md — `judo-platform-services/judo-services-healthcheck-osgi/src/main/java/hu/blackbelt/judo/services/healthcheck/jmx`

JMX bean exposing whether a JUDO application has started. `StatusTracker` registers the bean and keeps its state from OSGi service events.

| File | Purpose |
| --- | --- |
| `ApplicationInfo.java` | Lombok bean implementing `ApplicationInfoMBean` with field `started` (`isStarted`, `setStarted`). The field is plain and not volatile. |
| `ApplicationInfoMBean.java` | Standard MBean interface for `ApplicationInfo`. `isStarted()` is the only attribute. |
| `StatusTracker.java` | OSGi `EventHandler` registering `ApplicationInfo` as `hu.blackbelt.judo:type=<model>,name=Application`. Sets `started` on `JudoApplicationReady` `/REGISTERED` and `/UNREGISTERING` events of its `modelName`. `handleEvent` dereferences `applicationInfo` without a null check; `stop()` sets it to null. |
