# Spec Delta

## ADDED Requirements

### Requirement: Query factory component restores or builds the query model
`QueryFactoryComponent` SHALL have an optional static `PersistedQueryModel` reference and a `queryModelMode`
property (`auto` default, `load`, `build`), and SHALL obtain its `QueryFactory` through `QueryModelLoadOrBuild`. When
the decision builds, it SHALL build from the holder's expression model.

#### Scenario: Valid artifact in auto mode
- **WHEN** the component activates with a matching `PersistedQueryModel` in `auto` mode
- **THEN** the `QueryFactory` service is restored and an INFO line says so

#### Scenario: Absent, corrupt or stale artifact
- **WHEN** the artifact is absent, corrupt or stale in `auto` mode
- **THEN** the component builds the query model and registers the `QueryFactory`

#### Scenario: Strict load fails
- **WHEN** the mode is `load` and the artifact is absent, corrupt or stale
- **THEN** the activation fails with an error naming the reason

#### Scenario: Build mode
- **WHEN** the mode is `build`
- **THEN** the artifact is never opened

#### Scenario: Two model bundles
- **WHEN** two model bundles carrying query artifacts are deployed
- **THEN** each model's `QueryFactory` is restored from its own bundle's artifact

#### Scenario: Model bundle built before this change
- **WHEN** a model bundle built before this change (true-built expression model, no query file) is deployed in `auto` mode
- **THEN** the query model is built at boot as before, with an INFO line that the query artifact is absent

### Requirement: DAO activators target the persisted query model per model
`RdbmsDaoActivator` and `SingleDatasourceRdbmsDaoActivator` SHALL set the `persistedQueryModel.target` filter of
`QueryFactoryComponent` to the model name, and SHALL propagate `queryModelMode` from their `Config` interface attribute
through the `PIDS` entry for `QueryFactoryComponent`. `judo-platform-config-templates` SHALL carry the property.

#### Scenario: Per-model filter
- **WHEN** either activator creates `QueryFactoryComponent` for a model
- **THEN** the component configuration contains `persistedQueryModel.target` selecting that model's service

#### Scenario: Mode propagated
- **WHEN** an activator is configured with `queryModelMode`
- **THEN** every `QueryFactoryComponent` it creates carries that value

#### Scenario: Config templates carry the property
- **WHEN** `judo-platform-config-templates` is inspected
- **THEN** both `.template` files set `queryModelMode` (default `auto`, variable `queryModelMode`), both `.xml` files document it (the
  configuration mapper schema has no property element: the `.xml` carries the condition only), and `PlatformTemplatedConfigSetTest`
  asserts the default and the override and passes (it runs in the build: the module's surefire uses the JUnit 4 provider)

#### Scenario: Mode per model
- **WHEN** model A is configured with `load` (through `RdbmsDaoActivator`) and model B with `auto` (through
  `SingleDatasourceRdbmsDaoActivator` with `targetDatasourceModelName` A), and B's artifact is corrupt
- **THEN** B builds its query model and A is unaffected; a corrupt artifact of A (`load`) leaves A without a `QueryFactory` and B unaffected

### Requirement: Query factory component is activated once per model deployment
`QueryFactoryComponent` SHALL activate exactly once on deployment of a model bundle, and SHALL NOT re-activate before
the model services unregister on undeployment.

#### Scenario: Deploy and undeploy
- **WHEN** a model bundle with artifacts is deployed and then undeployed
- **THEN** the component activates once on deploy and does not re-activate before the model services unregister
