# Core Services Specification

## Purpose
Provides the foundational OSGi services for the JUDO Platform runtime, including dynamic component lifecycle management and identifier generation.

## Architecture
The core is built around `TrackerBasedComponentActivator<T>`, a generic component factory that dynamically creates and manages OSGi service configurations via ConfigurationAdmin. The `UUIDIdentifierProviderComponent` provides UUID-based entity identification. Both patterns are reused by nearly every other service module.

Key classes:
- `TrackerBasedComponentActivator<T>` — generic activator that tracks source services and creates dependent component configurations
- `TrackerBasedComponentConfigurator<T>` — interface for modules to declare which PIDs they need and their additional properties
- `UUIDIdentifierProviderComponent` — registers an `IdentifierProvider` service backed by `java.util.UUID`

## Requirements

### Requirement: Dynamic component lifecycle management
The TrackerBasedComponentActivator SHALL manage the lifecycle of dependent OSGi components based on the availability of tracked source services.

#### Scenario: Source service appears
- **GIVEN** a TrackerBasedComponentConfigurator is registered
- **WHEN** a matching source service (e.g., AsmModel, DataSource) is registered in the OSGi registry
- **THEN** the activator SHALL create ConfigurationAdmin factory configurations for all PIDs declared by the configurator

#### Scenario: Source service disappears
- **GIVEN** dependent component configurations have been created for a source service
- **WHEN** the source service is unregistered from the OSGi registry
- **THEN** the activator SHALL delete all associated ConfigurationAdmin configurations

#### Scenario: Configurator appears after the source service
- **GIVEN** a source service and the configurations of other configurators are present
- **WHEN** another TrackerBasedComponentConfigurator is registered
- **THEN** the activator SHALL create the configurations and custom services of the new configurator
- **AND** it SHALL NOT delete or create again the configurations of the others

#### Scenario: Source service and configurators appear at the same time
- **WHEN** a source service and configurators are registered by different threads
- **THEN** each pair of them SHALL be set up exactly once

### Requirement: UUID identifier generation
The platform SHALL provide a UUID-based IdentifierProvider service for entity identification.

#### Scenario: Generate identifier
- **WHEN** a component requests a new identifier from IdentifierProvider
- **THEN** the provider SHALL return a unique UUID string

### Requirement: Configuration-driven activation
All core components SHALL use `configurationPolicy=ConfigurationPolicy.REQUIRE` so they only activate when their configuration is present.

#### Scenario: Missing configuration
- **GIVEN** no ConfigurationAdmin configuration exists for a component
- **WHEN** the OSGi framework scans the component
- **THEN** the component SHALL NOT activate
