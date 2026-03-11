# Karaf Packaging Specification

## Purpose
Defines Apache Karaf feature descriptors and builds offline distributions for the JUDO Platform, enabling standalone deployment without network access to Maven repositories.

## Architecture
The packaging layer consists of:
- `judo-platform-karaf-features` — Karaf feature XML files defining platform feature groups (core, default, all) with dependencies
- `judo-platform-sdk-karaf-features` — SDK-specific feature descriptors
- `judo-platform-karaf-offline` — complete offline Karaf assembly using karaf-maven-plugin
- `judo-platform-sdk-karaf-offline` — SDK offline Karaf assembly
- `judo-platform-console-branding` — Karaf console branding (custom shell prompt/banner)

Key feature groups in `feature.xml`:
- `judo-platform-core` — minimum required features
- `judo-platform-default` — standard platform features
- `judo-platform-all` — all available features including optional ones

## Requirements

### Requirement: Feature descriptor completeness
The Karaf feature XML SHALL declare all OSGi bundle dependencies for each platform feature group.

#### Scenario: Core feature installation
- **WHEN** `feature:install judo-platform-core` is executed in Karaf
- **THEN** all core service bundles (core-osgi, dispatcher, DAO, persistence, security, CXF) SHALL be installed and started

#### Scenario: Feature dependency resolution
- **GIVEN** a feature that depends on other features
- **WHEN** the feature is installed
- **THEN** all transitive feature dependencies SHALL be resolved and installed

### Requirement: Offline distribution
The offline Karaf assembly SHALL include all required bundles and features for deployment without network access.

#### Scenario: Offline startup
- **GIVEN** a freshly unpacked karaf-offline distribution
- **WHEN** the Karaf instance is started
- **THEN** all platform features SHALL resolve from the local repository without network calls

### Requirement: Startup feature override
The offline assembly SHALL support overriding the startup feature via the `JUDO_STARTUP_FEATURE` environment variable.

#### Scenario: Custom startup feature
- **GIVEN** `JUDO_STARTUP_FEATURE=judo-platform-core` is set
- **WHEN** Karaf starts
- **THEN** only the core feature SHALL be installed at startup instead of the default

### Requirement: Console branding
The console-branding module SHALL customize the Karaf shell prompt and banner.

#### Scenario: Karaf shell
- **WHEN** a user connects to the Karaf shell
- **THEN** the JUDO Platform branding (custom banner and prompt) SHALL be displayed

### Requirement: Feature validation
The build SHALL validate Karaf feature descriptors unless skipped.

#### Scenario: Default build
- **WHEN** `./mvnw clean install` is run
- **THEN** Karaf feature validation SHALL verify all declared bundles are resolvable

#### Scenario: Skipped validation
- **WHEN** `./mvnw clean install -P!verify-feature` is run
- **THEN** feature validation SHALL be skipped for faster builds
