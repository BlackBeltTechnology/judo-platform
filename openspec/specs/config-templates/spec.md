# Configuration Templates Specification

## Purpose
Provides Freemarker-based configuration templates for all JUDO Platform services, enabling dynamic OSGi ConfigurationAdmin configuration generation.

## Architecture
The module contains ~50+ `.template` and `.xml` configuration files in `src/main/resources/judo-platform-config-templates/` that define default configurations for security, DAO, persistence, dispatcher, CXF, Keycloak, and other platform services. These templates are processed by the TrackerBasedComponentActivator to generate ConfigurationAdmin factory configurations.

## Requirements

### Requirement: Template-based configuration
Configuration templates SHALL be processed by Freemarker to generate OSGi ConfigurationAdmin configurations.

#### Scenario: Model deployment
- **GIVEN** a model is deployed and TrackerBasedComponentActivator creates component configurations
- **WHEN** the activator references a configuration template
- **THEN** the template SHALL be rendered with model-specific properties and registered as a ConfigurationAdmin configuration

### Requirement: Default configuration coverage
Templates SHALL provide default configurations for all platform service components.

#### Scenario: Service defaults
- **GIVEN** a fresh Karaf installation with no custom configuration
- **WHEN** a model is deployed
- **THEN** all required service components SHALL receive valid default configurations from the templates

### Requirement: Conditions belong to a template
Every condition file `<name>.xml` SHALL have a template `<name>.template`, otherwise the mapper ignores the condition.

#### Scenario: Index page switched off
- **GIVEN** `webApplicationIndex` is `false`
- **WHEN** the config set is processed
- **THEN** the index servlet component gets no configuration and the page is not registered

### Requirement: Name of the connection pool
`pax-jdbc.hikari.poolName` SHALL be written only when `hikariPoolName` is set.

#### Scenario: No name given
- **GIVEN** `hikariPoolName` is not set
- **WHEN** the config set is processed
- **THEN** HikariCP gives each pool its own name (`HikariPool-1`)

### Requirement: Connection pool selection
The variable `rdbmsDbPool` SHALL accept only `hikari` (default) and `none`, for the HSQLDB and the PostgreSQL database.

#### Scenario: Unknown pool
- **GIVEN** `rdbmsDbPool` has any other value, for example `dbcp2` or `transx`
- **WHEN** the templates are processed
- **THEN** the database SHALL NOT be configured, and an error in the log SHALL name the value and the allowed ones

### Requirement: Datasource factory selection
The variable `managedDatasourceFactory` SHALL accept only `none` (default).

#### Scenario: Unknown datasource factory
- **GIVEN** `managedDatasourceFactory` has any other value, for example `transx` of an older installation
- **WHEN** the templates are processed
- **THEN** the database SHALL NOT be configured, and an error in the log SHALL name the value and the allowed one

### Requirement: Configuration overridability
Template-generated configurations SHALL be overridable by user-provided ConfigurationAdmin configurations.

#### Scenario: Custom configuration
- **GIVEN** a user has placed a custom `.cfg` file in Karaf's `etc/` directory
- **WHEN** the template-generated and custom configurations conflict
- **THEN** the custom configuration SHALL take precedence
