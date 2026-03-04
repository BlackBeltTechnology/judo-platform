# Model Deployment Specification

## Purpose
Enables dynamic deployment, update, and undeployment of JUDO models (PSM/ESM) at runtime without restarting the Karaf container, supporting both file-based and bundle-based deployment.

## Architecture
Two deployment mechanisms:
1. **File-based** (`karaf-model-deployer`) — `ModelDeployer` implements Karaf's `ArtifactInstaller`/`ArtifactListener` to watch a deploy directory for PSM/ESM model files
2. **Bundle-based** (`model-bundle-deployer`) — `ModelBundleTracker` tracks OSGi bundles with the `Judo-Models` header and deploys contained models

Supporting modules:
- `karaf-proxy-configurator` — configures HTTP proxy settings for Karaf
- `karaf-bundle-watch-configurator` — configures the bundle watch directory for auto-redeployment

Key classes:
- `ModelDeployer` — ArtifactInstaller that loads PSM/ESM models from files, computes hashes for change detection
- `ModelBundleTracker` — BundleTracker that registers model services from bundles via ModelRegisterCallback/ModelUnregisterCallback
- `BundleModelHolder` — holds model metadata (AsmModel, RdbmsModel, LiquibaseModel, etc.)
- `BundleModelRegistrations` — manages service registrations for bundle-deployed models
- `ProxyConfigurator` — applies HTTP proxy settings to Karaf
- `BundleWatchConfigurator` — sets the bundle watch directory

## Requirements

### Requirement: File-based model deployment
ModelDeployer SHALL deploy PSM/ESM model files placed in the Karaf deploy directory.

#### Scenario: New model file
- **GIVEN** a PSM or ESM model file is placed in the deploy directory
- **WHEN** Karaf's file installer detects the file
- **THEN** ModelDeployer SHALL load the model, register it as an OSGi service, and fire a deployment event via EventAdmin

#### Scenario: Model file updated
- **GIVEN** a previously deployed model file is modified
- **WHEN** ModelDeployer detects the file hash has changed
- **THEN** the old model SHALL be unregistered and the new version SHALL be loaded and registered

#### Scenario: Model file removed
- **GIVEN** a deployed model file is deleted from the deploy directory
- **WHEN** ModelDeployer detects the removal
- **THEN** the model SHALL be unregistered from the OSGi registry

#### Scenario: Non-model file
- **GIVEN** a file that is not a PSM or ESM model
- **WHEN** ModelDeployer's `canHandle(File)` is called
- **THEN** it SHALL return false and ignore the file

### Requirement: Bundle-based model deployment
ModelBundleTracker SHALL deploy models contained within OSGi bundles that have the `Judo-Models` bundle header.

#### Scenario: Model bundle installed
- **GIVEN** an OSGi bundle with `Judo-Models` header is installed
- **WHEN** ModelBundleTracker detects the bundle
- **THEN** the tracker SHALL extract model artifacts and register them as OSGi services via BundleModelRegistrations

#### Scenario: Model bundle uninstalled
- **GIVEN** a model bundle is uninstalled
- **WHEN** ModelBundleTracker detects the removal
- **THEN** all model service registrations from that bundle SHALL be removed

### Requirement: Transformation tracing
BundleModelRegistrations SHALL maintain ASM-to-RDBMS and ASM-to-Keycloak transformation traces for deployed models.

#### Scenario: Model with RDBMS mapping
- **GIVEN** a model bundle contains ASM-to-RDBMS transformation trace
- **WHEN** the bundle is deployed
- **THEN** the Asm2RdbmsTransformationTrace SHALL be registered as an OSGi service

### Requirement: Bundle watch configuration
BundleWatchConfigurator SHALL configure Karaf to watch a directory for bundle changes.

#### Scenario: Watch directory configured
- **WHEN** BundleWatchConfigurator activates
- **THEN** Karaf SHALL monitor the configured directory for new or updated bundles
