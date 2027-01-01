# AGENTS.md — `judo-platform-services/judo-services-security-keycloak-osgi/src/main/java/hu/blackbelt/judo/services/security/keycloak/osgi`

Keycloak security activator: OSGi tracker configurator for `KeycloakModel` datasources, choosing which Keycloak components are started and wiring their properties.

| File | Purpose |
| --- | --- |
| `KeycloakSecurityActivator.java` | `TrackerBasedComponentConfigurator<KeycloakModel>` with `Config` (`managementEnabled`, `allowOrigin` without default, retry settings). `getPIDs` returns all PIDs when `managementEnabled`, else only `KeycloakConnectorComponent`. For the target datasource it calls `removeAll` on immutable `PIDS.keySet()` or `Arrays.asList`, which throws UnsupportedOperationException. |
