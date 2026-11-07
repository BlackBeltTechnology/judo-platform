# Spec Delta

## ADDED Requirements

### Requirement: Query transformation feature
`judo-platform-karaf-features` SHALL declare a feature `judo-tatami-asm2query`, modelled on
`judo-tatami-asm2expression`, carrying the `judo-tatami-asm2query` bundle and the features meta asm, expression,
expression-asm, measure, jql, query and tatami-core (plus `judo-tatami-asm2expression` and `apache-commons-lang3`, which the bundle imports). It SHALL use `${judo-tatami-version}` as its feature version and
`${judo-tatami-base-version}` for the bundle.

#### Scenario: Feature resolves
- **WHEN** `judo-tatami-asm2query` is installed
- **THEN** it and all its dependency features resolve

### Requirement: Expression services feature drops the removed bundle
The feature `judo-services-expression` SHALL NOT carry the `judo-runtime-core-expression` bundle (module removed) and
SHALL depend on the `judo-tatami-asm2query` feature instead.

#### Scenario: Expression services install
- **WHEN** `judo-services-expression` is installed
- **THEN** no `judo-runtime-core-expression` bundle is required and `judo-tatami-asm2query` is installed

### Requirement: Dependent features install the query transformation feature
The features `judo-services-expression`, `judo-services-persistence`, `judo-tatami-workflow` and
`judo-services-model-bundle-deployer` (its bundle imports `PersistedQueryModel`) SHALL depend on `judo-tatami-asm2query`;
`judo-services-persistence` SHALL NOT carry the removed `judo-runtime-core-expression` bundle either.

#### Scenario: Platform install
- **WHEN** the platform features are installed
- **THEN** `judo-tatami-asm2query` is installed and the `QueryFactory` service is registered

#### Scenario: Platform boot with a model bundle
- **WHEN** `judo-platform-itest` boots with a model bundle carrying the query artifact
- **THEN** all features resolve and `QueryFactory` is restored
