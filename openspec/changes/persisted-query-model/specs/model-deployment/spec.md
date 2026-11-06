# Spec Delta

## ADDED Requirements

### Requirement: Bundle model holder extracts expressions with lambda scope false
`BundleModelHolder` SHALL pass a `JqlExpressionBuilderConfig` with `resolveOnlyCurrentLambdaScope=false` to its
`AsmJqlExtractor`. Extraction over an expression model that was built with `false` SHALL add no bindings, and every `QueryModelInfo` expression reference SHALL resolve to an object present before the extraction.

#### Scenario: Extraction configuration
- **WHEN** a model bundle carrying ASM, measure and expression models is loaded by `BundleModelHolder`
- **THEN** the extractor is created with lambda scope resolution `false`

#### Scenario: Extraction over a false-built expression model
- **WHEN** the bundle's `-expression.model` was built with lambda scope `false`
- **THEN** the extraction adds no bindings, and every `QueryModelInfo` expression reference resolves to an object present before the extraction

### Requirement: Bundle model holder digests the model files and locates the query artifact
`BundleModelHolder` SHALL compute the SHA-256 of the complete bytes of the ASM, measure and expression model files
while loading them, and SHALL locate `model/<name>-query.model` in the bundle as a stream supplier. It SHALL NOT read
the query artifact itself.

#### Scenario: Bundle carries the query artifact
- **WHEN** the model bundle contains `model/<name>-query.model`
- **THEN** the holder exposes a locator for it and the file has not been opened

#### Scenario: Bundle has no query artifact
- **WHEN** the model bundle contains no `model/<name>-query.model`
- **THEN** the holder exposes no locator and loading the models succeeds

#### Scenario: No measure model
- **WHEN** the bundle carries no measure model
- **THEN** the measure digest is `none`

### Requirement: Persisted query model service registration order
`BundleModelRegistrations` SHALL register a `PersistedQueryModel` service, carrying the model-name property, before it
registers the model services of the bundle, and SHALL unregister it after unregistering them.

#### Scenario: Deploy order
- **WHEN** a model bundle with a query artifact is deployed
- **THEN** the `PersistedQueryModel` service is registered before the ASM, measure and expression model services

#### Scenario: Undeploy order
- **WHEN** the model bundle is undeployed
- **THEN** the `PersistedQueryModel` service is unregistered after the model services

#### Scenario: Digests travel with the service
- **WHEN** the `PersistedQueryModel` service is registered
- **THEN** it carries the service properties `name`, `asmDigest`, `measureDigest` and `expressionDigest` (the digests of the files the
  holder loaded, `none` without a measure model); `QueryFactoryComponent` hands them to the load-or-build decision

#### Scenario: Bundle without the artifact
- **WHEN** a model bundle has no query artifact
- **THEN** no `PersistedQueryModel` service is registered for it
