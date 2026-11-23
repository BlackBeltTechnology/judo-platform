# Spec Delta

## MODIFIED Requirements

### Requirement: Feature descriptor completeness
The Karaf feature XML SHALL declare all OSGi bundle dependencies for each platform feature group.

#### Scenario: Core feature installation
- **WHEN** `feature:install judo-platform-core` is executed in Karaf
- **THEN** all core service bundles (core-osgi, dispatcher, DAO, persistence, security, CXF) SHALL be installed and started

#### Scenario: Feature dependency resolution
- **GIVEN** a feature that depends on other features
- **WHEN** the feature is installed
- **THEN** all transitive feature dependencies SHALL be resolved and installed

#### Scenario: Persistence requires epsilon-runtime
- **GIVEN** the stopgap of change rdbms-incremental-without-epsilon (JNG-6446)
- **WHEN** `judo-services-persistence` or `judo-platform-core` is verified (`karaf:verify`) or installed
- **THEN** the `epsilon-runtime` feature is resolved, because the `judo-services-persistence` bundle imports `hu.blackbelt.epsilon.runtime.execution.impl` without `resolution:=optional`
- **AND** removing `epsilon-runtime` from the feature makes `karaf:verify` fail on the unresolved package
- **AND** installing the feature on a Karaf where `judo-meta-rdbms` was resolved without Epsilon rewires that bundle to `org.eclipse.epsilon.etl` and `hu.blackbelt.epsilon.runtime.execution.impl`
