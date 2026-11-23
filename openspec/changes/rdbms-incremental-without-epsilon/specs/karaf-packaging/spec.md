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

#### Scenario: Persistence installs no Epsilon
- **GIVEN** the Epsilon-free compatibility check of change rdbms-incremental-without-epsilon (JNG-6446; the stopgap that made `judo-services-persistence` require `epsilon-runtime` is reverted)
- **WHEN** `judo-services-persistence` or `judo-platform-core` is verified (`karaf:verify`) or installed
- **THEN** no `epsilon-runtime` feature is resolved and no `hu.blackbelt.epsilon*` or `org.eclipse.epsilon*` bundle is installed
- **AND** the `judo-services-persistence` bundle has no `hu.blackbelt.epsilon.*` import
- **AND** the startup schema compatibility check still decides and `SchemaIsReady` is registered
