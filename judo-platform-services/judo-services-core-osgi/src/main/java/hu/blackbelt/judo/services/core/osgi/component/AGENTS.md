# AGENTS.md — `judo-platform-services/judo-services-core-osgi/src/main/java/hu/blackbelt/judo/services/core/osgi/component`

Core OSGi DS components that register shared judo services.

| File | Purpose |
| --- | --- |
| `UUIDIdentifierProviderComponent.java` | DS component registering `UUIDIdentifierProvider` as `IdentifierProvider`, with the component properties. `deactivate` swallows any exception from `unregister`. |
