# Dispatcher Specification

## Purpose
Routes incoming operations to the appropriate handlers, managing validation, metrics collection, variable resolution, file storage, identity signing, and actor resolution for each request.

## Architecture
The `DispatcherServiceActivator` implements `TrackerBasedComponentConfigurator<AsmModel>` and creates 20+ component configurations when an AsmModel appears. The central `DefaultDispatcherComponent` receives an operation call and orchestrates validation, variable resolution, actor resolution, and DAO interaction.

Key classes:
- `DispatcherServiceActivator` — creates component PIDs based on model configuration (including filestore type: filesystem, S3, or RDBMS)
- `DefaultDispatcherComponent` — main dispatcher with 18+ @Reference dependencies (DAO, DataTypeManager, TokenIssuer, TokenValidator, IdentifierSigner, MetricsCollector, ValidatorProvider, etc.)
- `DefaultVariableResolverComponent` and variants — resolve principal, access token, actor, current date/time/timestamp, environment variables, and request parameters
- `DefaultValidatorComponent` / `DefaultPayloadValidatorComponent` — validate operations and payloads
- `DefaultIdentifierSignerComponent` — signs entity identifiers
- `DefaultMetricsCollectorComponent` — collects operation metrics
- `DefaultActorResolverComponent` — resolves the current actor/principal

## Requirements

### Requirement: Operation dispatching
The Dispatcher SHALL route incoming operations to the correct DAO or function handler based on the AsmModel metadata.

#### Scenario: Standard CRUD operation
- **GIVEN** an AsmModel is deployed with entity definitions
- **WHEN** a CRUD operation (create, read, update, delete) is dispatched
- **THEN** the Dispatcher SHALL delegate to the DAO and return the result

### Requirement: Variable resolution
The Dispatcher SHALL resolve all platform variables before executing operations.

#### Scenario: Timestamp variable
- **GIVEN** an operation references `$currentTimestamp`
- **WHEN** the operation is dispatched
- **THEN** DefaultCurrentTimestampVariableResolverComponent SHALL inject the current timestamp

#### Scenario: Actor variable
- **GIVEN** an authenticated request with a resolved actor
- **WHEN** the operation references `$actor`
- **THEN** DefaultActorVariableResolverComponent SHALL inject the actor entity

### Requirement: Payload validation
The Dispatcher SHALL validate operation payloads before execution.

#### Scenario: Invalid payload
- **GIVEN** a payload that violates model constraints
- **WHEN** the operation is dispatched
- **THEN** the ValidatorProvider SHALL reject the payload with validation errors

### Requirement: Filestore selection
The DispatcherServiceActivator SHALL configure the appropriate filestore type based on model configuration.

#### Scenario: S3 filestore
- **GIVEN** an AsmModel configured with S3 file storage
- **WHEN** the activator creates component configurations
- **THEN** the S3-based filestore components SHALL be registered

#### Scenario: Filesystem filestore
- **GIVEN** an AsmModel configured with filesystem file storage (default)
- **WHEN** the activator creates component configurations
- **THEN** the filesystem-based filestore components SHALL be registered

### Requirement: Metrics collection
The DefaultMetricsCollectorComponent SHALL collect timing and count metrics for dispatched operations.

#### Scenario: Operation completes
- **WHEN** an operation finishes (success or failure)
- **THEN** the MetricsCollector SHALL record the operation name, duration, and outcome
