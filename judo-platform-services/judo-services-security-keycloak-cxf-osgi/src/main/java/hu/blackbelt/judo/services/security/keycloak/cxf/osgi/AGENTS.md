# AGENTS.md — `judo-platform-services/judo-services-security-keycloak-cxf-osgi/src/main/java/hu/blackbelt/judo/services/security/keycloak/cxf/osgi`

Keycloak login wiring for CXF: OSGi activator that configures `KeycloakLoginInterceptorComponent` per `AsmModel` datasource.

| File | Purpose |
| --- | --- |
| `KeycloakCxfSecurityActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>` with `Config.targetDatasourceModelName`. `getPIDs` offers `KeycloakLoginInterceptorComponent` with `acceptableClients`. Sets `asmModel.target`, `openIdConfigurationProvider.target`, `realmExtractor.target`. `getPIDs` has no null check on `config`. The class has no Designate annotation, so `Config` is not linked to metatype. |
