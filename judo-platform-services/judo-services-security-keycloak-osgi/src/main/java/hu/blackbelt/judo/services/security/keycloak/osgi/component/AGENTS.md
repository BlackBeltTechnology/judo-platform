# AGENTS.md — `judo-platform-services/judo-services-security-keycloak-osgi/src/main/java/hu/blackbelt/judo/services/security/keycloak/osgi/component`

OSGi components of the Keycloak security stack: connector, admin client, realm synchronizer, user manager and the three password policies.

| File | Purpose |
| --- | --- |
| `KeycloakAdminClientComponent.java` | `@Reference(GREEDY)` on `KeycloakConnector`. `activate` registers a `KeycloakAdminClient` with the component properties. `deactivate` unregisters it and swallows exceptions in an empty catch. |
| `KeycloakConnectorComponent.java` | `Config`: `serverUrl`, `publicUrl`, `adminUser`, `adminPassword` (password type), optional `clientSecret`. `activate` builds `KeycloakConnector` and registers it as `KeycloakConnector` and `OpenIdConfigurationProvider`. `objectMapper` is filtered on `source=judo-services-jackson-objectmapper` and `type=extended`. |
| `KeycloakRealmSynchronizerComponent.java` | `Config` access types go through `KeycloakRealmSynchronizer.AccessType.valueOf`, so an invalid string throws in `activate`. `cors_allowOrigin()` has no default. `activate` registers the synchronizer, registers `IdentityManagerReady` through a callback and calls `synchronizeAllRealms()` at the end of `activate`. |
| `KeycloakUserManagerComponent.java` | `Config`: `enabled`, `updateExistingUsers`, required `requiredActions`, retry settings. Optional DYNAMIC `identityManagerReady` reference toggles `setIdentityManagerReady` on the user manager. `activate` registers it as `UserManager`. `deactivate` swallows exceptions. |
| `NoPasswordPolicyComponent.java` | Registers `NoPasswordPolicy` as `PasswordPolicy` with the component properties. `deactivate` unregisters it and swallows exceptions in an empty catch. |
| `SameEmailPasswordPolicyComponent.java` | Registers `SameEmailPasswordPolicy` as `PasswordPolicy`. Imports `NoPasswordPolicy`, `Map` and `Optional`, none of them used. |
| `SameUsernamePasswordPolicyComponent.java` | Registers `SameUsernamePasswordPolicy` as `PasswordPolicy`. Imports `SameEmailPasswordPolicy`, `Map` and `Optional`, none of them used. |
