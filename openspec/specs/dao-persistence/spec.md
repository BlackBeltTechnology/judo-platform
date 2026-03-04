# DAO & Persistence Specification

## Purpose
Provides the data access layer and database persistence infrastructure, including RDBMS DAO operations, Liquibase schema management, and multi-dialect support for HSQLDB and PostgreSQL.

## Architecture
The persistence layer has three tiers:
1. **DAO layer** — `RdbmsDaoComponent` and `RdbmsInstanceCollectorComponent` execute queries and mutations via `SelectStatementExecutor` / `ModifyStatementExecutor`
2. **Persistence layer** — `LiquibaseModelTrackerWithPrehook` manages schema migrations and signals readiness via `SchemaIsReady` / `PersistenceReady` marker services
3. **Dialect layer** — HSQLDB and PostgreSQL modules provide dialect-specific SQL generation, parameter mapping, and sequence providers

Key classes:
- `RdbmsDaoActivator` — creates DAO components when a DataSource appears (PIDs: RdbmsDaoComponent, RdbmsInstanceCollectorComponent, RdbmsResolverComponent, QueryFactoryComponent, SelectStatementExecutorComponent, ModifyStatementExecutorComponent, RdbmsBuilderComponent)
- `RdbmsCompositeDaoActivator` / `UserManagerdWrapperDaoComponent` — wraps DAO with user manager for composite operations
- `HsqldbComponentActivator` / `PostgresqlComponentActivator` — create dialect-specific components (ParameterMapper, Dialect, MapperFactory, Sequence)
- `HsqldbServer` — embedded HSQLDB TCP server for development

## Requirements

### Requirement: RDBMS data access
The DAO layer SHALL provide CRUD operations on entities defined in the AsmModel through RDBMS queries.

#### Scenario: Query execution
- **GIVEN** a deployed AsmModel with entity definitions and a ready DataSource
- **WHEN** a select operation is requested
- **THEN** SelectStatementExecutorComponent SHALL execute the SQL query and return mapped results

#### Scenario: Mutation execution
- **GIVEN** a deployed AsmModel and a ready DataSource
- **WHEN** a create, update, or delete operation is requested
- **THEN** ModifyStatementExecutorComponent SHALL execute the SQL mutation within a transaction

### Requirement: Schema management via Liquibase
The persistence layer SHALL apply Liquibase changesets to initialize and migrate the database schema.

#### Scenario: Initial schema creation
- **GIVEN** a new LiquibaseModel is deployed and a DataSource is available
- **WHEN** the LiquibaseModelTracker detects the model
- **THEN** Liquibase SHALL apply all changesets and register a SchemaIsReady service

#### Scenario: Schema pre-hook
- **GIVEN** a model requires pre-hook initialization
- **WHEN** the LiquibaseModelTrackerWithPrehook processes the model
- **THEN** the pre-hook configuration SHALL be created before schema migration begins

### Requirement: Multi-dialect support
The platform SHALL support HSQLDB and PostgreSQL through pluggable dialect components.

#### Scenario: HSQLDB dialect activation
- **GIVEN** an AsmModel is deployed with HSQLDB configuration
- **WHEN** HsqldbComponentActivator processes the model
- **THEN** HsqldbDialectComponent, HsqldbRdbmsParameterMapperComponent, and HsqldbMapperFactoryComponent SHALL be registered

#### Scenario: PostgreSQL dialect activation
- **GIVEN** an AsmModel is deployed with PostgreSQL configuration
- **WHEN** PostgresqlComponentActivator processes the model
- **THEN** PostgresqlDialectComponent, PostgresqlRdbmsParameterMapperComponent, and PostgresqlMapperFactoryComponent SHALL be registered

#### Scenario: PostgreSQL connection testing
- **GIVEN** a PostgreSQL DataSource configuration
- **WHEN** PostgresqlConnectionTester validates the connection
- **THEN** the tester SHALL verify connectivity before registering the DataSource as ready

### Requirement: Embedded HSQLDB server
HsqldbServer SHALL provide an embedded HSQLDB TCP server for development and testing.

#### Scenario: Server startup
- **GIVEN** HsqldbServer configuration is present
- **WHEN** the component activates
- **THEN** an HSQLDB server SHALL start on the configured TCP port and register a DataSource configuration

#### Scenario: Server shutdown
- **WHEN** the HsqldbServer component deactivates
- **THEN** the server SHALL stop and the DataSource configuration SHALL be removed

### Requirement: DAO composition
The composite DAO layer SHALL wrap the base DAO with user manager functionality.

#### Scenario: User-managed DAO
- **GIVEN** a DataSource is available
- **WHEN** RdbmsCompositeDaoActivator processes it
- **THEN** a UserManagerdWrapperDaoComponent SHALL be registered with type=composite wrapping the base DAO
