# AGENTS.md — `judo-platform-services/judo-services-security-keycloak-cxf-osgi/src/main/java/hu/blackbelt/judo/services/security/keycloak/cxf/osgi/component`

OSGi component that registers the Keycloak login interceptor as a CXF `Interceptor` service.

| File | Purpose |
| --- | --- |
| `KeycloakLoginInterceptorComponent.java` | `Config.acceptableClients` (format `ActorFQN=client1,client2;...`). Four GREEDY references: `RealmExtractor`, `AsmModel`, `OpenIdConfigurationProvider`, `TransformationTraceService`. `activate` parses the mapping with `AcceptableClientsParser` and registers `KeycloakLoginInterceptor` as `Interceptor`. `deactivate` swallows exceptions in an empty catch. |
