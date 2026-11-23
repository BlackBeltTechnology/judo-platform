# Spec Delta

## ADDED Requirements

### Requirement: Schema compatibility decision at startup
When a stored model version exists, the `LiquibaseModelDataSourcePrehook` SHALL register `SchemaIsReady` (property
`judo.model.name`) only if the stored RDBMS model is identical to the deployed one. On an empty database it SHALL apply the
Liquibase model, store the version and register `SchemaIsReady` without a comparison. A difference is logged as
`There are RDBMS model changes which have not been applied` and retried `schemaRetryMaxAttempts` times (default 1000).

#### Scenario: First start
- **GIVEN** an empty file HSQLDB
- **WHEN** the pre-hook starts with model M
- **THEN** the version row is stored and `SchemaIsReady` is registered and no comparison is logged

#### Scenario: Restart with the identical model
- **GIVEN** a database with the stored version of model M
- **WHEN** the pre-hook restarts with M
- **THEN** `SchemaIsReady` is registered and no ERROR is logged by the pre-hook

#### Scenario: Restart with a changed model
- **GIVEN** a database with the stored version of model M and `schemaRetryMaxAttempts=1`
- **WHEN** the pre-hook restarts with M plus one column
- **THEN** `SchemaIsReady` is not registered and the log has `There are RDBMS model changes which have not been applied` with the changed table

### Requirement: Check failure classification
The pre-hook SHALL sort the completion cause of the check with a package-private static classifier; the first match wins:
no cause is ready; any `java.lang.Error` anywhere in the cause chain (also inside a `CompletionException` or an
`IllegalStateException`) is logged as `RDBMS schema compatibility check could not run` with the cause; otherwise
`Could not find compatible schema model` is logged. Retry behaviour is unchanged.

#### Scenario: Linkage error in the check
- **WHEN** the check completes with `CompletionException(NoClassDefFoundError)`, `NoSuchMethodError`, `ExceptionInInitializerError` or `IllegalStateException(cause NoSuchFieldError)`
- **THEN** `RDBMS schema compatibility check could not run` is logged and `SchemaIsReady` is not registered

#### Scenario: Plain model difference
- **WHEN** the check completes with a plain `IllegalStateException`
- **THEN** `Could not find compatible schema model` is logged

#### Scenario: Check succeeded
- **WHEN** the check completes with no failure
- **THEN** `SchemaIsReady` is registered

### Requirement: Compatibility check runs without Epsilon
The startup schema compatibility check (`CheckRdbmsModelCompatibility`) SHALL run on the Java `RdbmsIncrementalTransformation`
of `judo-meta-rdbms` and SHALL load no Epsilon class. The `judo-services-persistence` feature SHALL install no Epsilon bundle.

#### Scenario: Persistence feature installed without Epsilon
- **GIVEN** a Karaf with `judo-meta-rdbms` and no Epsilon bundle
- **WHEN** the feature `judo-services-persistence-hsqldb` is installed
- **THEN** no `hu.blackbelt.epsilon*` or `org.eclipse.epsilon*` bundle is installed

#### Scenario: Decision without Epsilon
- **GIVEN** the persistence feature installed with no Epsilon bundle and a database with the stored version of model M
- **WHEN** the pre-hook starts with M, then restarts with M
- **THEN** `SchemaIsReady` is registered after each start and no ERROR is logged by the pre-hook
