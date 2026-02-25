# Job Scheduling Specification

## Purpose
Provides initialization script execution and job scheduling capabilities for the JUDO Platform runtime.

## Architecture
The job module consists of:
- `InitScriptExecutor` (interface) — contract for executing initialization scripts
- `InitScriptsCompleted` (marker interface) — signals that all init scripts have completed
- `JobActivator` — TrackerBasedComponentConfigurator that creates InitScriptExecutor configurations when an AsmModel appears

Key classes:
- `InitScriptExecutor` — service interface for script execution
- `InitScriptsCompleted` — marker service registered after all init scripts finish
- `JobActivator` — creates job components when AsmModel is deployed

## Requirements

### Requirement: Initialization script execution
The platform SHALL execute initialization scripts when a model is first deployed.

#### Scenario: Model first deployment
- **GIVEN** an AsmModel is deployed for the first time
- **WHEN** JobActivator creates the InitScriptExecutor configuration
- **THEN** the InitScriptExecutor SHALL run all initialization scripts defined in the model

### Requirement: Init completion signaling
The platform SHALL signal when all initialization scripts have completed.

#### Scenario: Scripts complete
- **GIVEN** all initialization scripts have executed successfully
- **WHEN** the last script finishes
- **THEN** an InitScriptsCompleted marker service SHALL be registered

### Requirement: Model-scoped job activation
JobActivator SHALL create job components only for deployed AsmModels.

#### Scenario: Model deployed
- **GIVEN** JobActivator is active
- **WHEN** an AsmModel appears in the OSGi registry
- **THEN** InitScriptExecutor component configuration SHALL be created for that model
