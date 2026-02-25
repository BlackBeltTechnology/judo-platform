# Transaction Management Specification

## Purpose
Provides transaction management abstractions and implementations for the JUDO Platform, supporting both Spring and PAX TranX transaction managers with managed datasource factories.

## Architecture
The transaction layer consists of:
- **API** (`transaction-api`) — `ManagedDatasourceFactory` and `LoopbackDatasourceFactory` interfaces for creating managed/loopback datasources
- **Spring** (`transaction-spring`) — bridges managed datasources to Spring `PlatformTransactionManager`
- **TranX** (`transaction-transx`) — creates TranX-managed datasources and bridges TranX transaction managers

Key classes:
- `ManagedDatasourceFactory` (interface) — `DataSource create(DataSource, String name)`
- `LoopbackDatasourceFactory` (interface) — creates loopback datasources
- `TransxManagedDatasourceFactory` — implements ManagedDatasourceFactory using PAX TranX
- `ManagedDAODataSourceToPlatformTransactionManagerTracker` — tracks managed DataSources and registers Spring PlatformTransactionManager
- `TransxTransactionManagerToPlatformTransactionManagerTracker` — bridges TranX to Spring PlatformTransactionManager

## Requirements

### Requirement: Managed datasource creation
ManagedDatasourceFactory implementations SHALL wrap raw DataSources with transaction-aware management.

#### Scenario: TranX managed datasource
- **GIVEN** a raw DataSource and TransxManagedDatasourceFactory
- **WHEN** `create(dataSource, name)` is called
- **THEN** a TranX-managed DataSource SHALL be returned that participates in XA transactions

### Requirement: Spring transaction manager bridge
The Spring module SHALL create a PlatformTransactionManager for each managed DataSource.

#### Scenario: Managed DataSource appears
- **GIVEN** a managed DataSource is registered in the OSGi registry
- **WHEN** ManagedDAODataSourceToPlatformTransactionManagerTracker detects it
- **THEN** a Spring PlatformTransactionManager SHALL be registered targeting that DataSource

### Requirement: TranX transaction manager bridge
The TranX module SHALL bridge TranX transaction managers to Spring PlatformTransactionManager.

#### Scenario: TranX transaction manager appears
- **GIVEN** a TranX TransactionManager is available
- **WHEN** TransxTransactionManagerToPlatformTransactionManagerTracker detects it
- **THEN** a Spring PlatformTransactionManager SHALL be registered wrapping the TranX manager
