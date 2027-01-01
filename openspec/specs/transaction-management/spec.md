# Transaction Management Specification

## Purpose
Provides transaction management abstractions and implementations for the JUDO Platform, with Spring transaction managers and managed datasource factories.

## Architecture
The transaction layer consists of:
- **API** (`transaction-api`) — interface `ManagedDatasourceFactory` and its implementation `LoopbackDatasourceFactory`
- **Spring** (`transaction-spring`) — bridges managed datasources to Spring `PlatformTransactionManager`

Key classes:
- `ManagedDatasourceFactory` (interface) — `DataSource create(DataSource, String name)`
- `LoopbackDatasourceFactory` — its only implementation, returns the raw DataSource
- `ManagedDAODataSourceToPlatformTransactionManagerTracker` — tracks managed DataSources and registers Spring PlatformTransactionManager

## Requirements

### Requirement: Managed datasource creation
The platform SHALL get the DataSource of a model from a `ManagedDatasourceFactory`. Transactions are handled by the JDBC DataSource and the Spring transaction manager.

#### Scenario: Loopback datasource
- **GIVEN** a raw DataSource and LoopbackDatasourceFactory
- **WHEN** `create(dataSource, name)` is called
- **THEN** the same DataSource SHALL be returned

### Requirement: Spring transaction manager bridge
The Spring module SHALL create a PlatformTransactionManager for each managed DataSource.

#### Scenario: Managed DataSource appears
- **GIVEN** a managed DataSource is registered in the OSGi registry
- **WHEN** ManagedDAODataSourceToPlatformTransactionManagerTracker detects it
- **THEN** a Spring PlatformTransactionManager SHALL be registered targeting that DataSource
