# AGENTS.md — `judo-platform-services/judo-services-jackson-objectmapper/src/main/java/hu/blackbelt/judo/services/jackson/objectmapper`

Registers the default JUDO Jackson `ObjectMapper` as an OSGi service.

| File | Purpose |
| --- | --- |
| `JudoDefaultObjectMapperActivator.java` | Component `JudoDefaultObjectMapperActivator`: `activate` registers an `ObjectMapper` from `ObjectMapperFactory.createObjectMapper()` with `source` and `type=extended`. `deactivate` dereferences the registration with no null check and calls `e.getMessage().startsWith` without a null check. |
