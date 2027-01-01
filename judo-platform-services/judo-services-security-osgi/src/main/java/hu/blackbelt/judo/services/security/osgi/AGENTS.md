# AGENTS.md — `judo-platform-services/judo-services-security-osgi/src/main/java/hu/blackbelt/judo/services/security/osgi`

Generic security OSGi wiring for `AsmModel` datasources: the `IdentityManagerReady` marker service, a no-identity-manager configurator and the `SecurityActivator`.

| File | Purpose |
| --- | --- |
| `IdentityManagerReady.java` | Plain `@Component` class registered as service `IdentityManagerReady`, not an interface. The Keycloak realm synchronizer component registers an anonymous subclass (`new IdentityManagerReady(){}`). |
| `NoIdentityManager.java` | `AsmModel` configurator. `getPIDs` returns the `IdentityManagerReady` PID for every instance, without the target-datasource check. Declares no `Config`. |
| `SecurityActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>` with `Config.targetDatasourceModelName`. Offers `PathInfoRealmExtractorComponent` and removes it for the target datasource. `getPIDs` uses `config` without a null check. |
