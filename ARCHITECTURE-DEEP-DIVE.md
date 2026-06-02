# JUDO Platform Architecture Deep Dive

## Table of Contents

1. [Overview](#overview)
2. [Model Tracking System](#model-tracking-system)
3. [Service Tracking & Data Access (DAO Layer)](#service-tracking--data-access-dao-layer)
4. [Liquibase Schema Migration](#liquibase-schema-migration)
5. [Request Flow: HTTP to Database](#request-flow-http-to-database)
6. [Appendix: Key Classes Reference](#appendix-key-classes-reference)

---

## Overview

The JUDO Platform is an **OSGi-based runtime** that deploys model-driven REST APIs inside Apache Karaf. Its architecture revolves around three core mechanisms:

1. **Model Tracking** — Dynamically discovers and wires model-driven services at runtime
2. **Service Tracking (DAO)** — Composes the data access layer from tracked OSGi services
3. **Liquibase Schema Migration** — Automatically creates/validates database schemas when models deploy

All three mechanisms use the **OSGi ServiceTracker pattern** — when a service appears in the registry, dependent components are automatically created and wired together.

### Central Design Pattern: TrackerBasedComponentActivator

```
┌─────────────────────────────────────────────────────────────┐
│                   OSGi Service Registry                     │
│                                                             │
│  ┌───────────┐   ┌───────────┐   ┌───────────┐             │
│  │ AsmModel  │   │ DataSource│   │ Liquibase │             │
│  │ (name=X)  │   │ (name=X)  │   │  Model    │             │
│  └─────┬─────┘   └─────┬─────┘   └─────┬─────┘             │
│        │               │               │                    │
│  ┌─────▼─────────────────────────────────────────────────┐  │
│  │       TrackerBasedComponentActivator<T>                │  │
│  │                                                       │  │
│  │  Inner: SourceTracker extends ServiceTracker<T,T>     │  │
│  │    ├── addingService()  → install(name, instance)     │  │
│  │    └── removedService() → uninstall(name)             │  │
│  │                                                       │  │
│  │  For each TrackerBasedComponentConfigurator<T>:        │  │
│  │    1. getPIDs(instance)         → list of factory PIDs│  │
│  │    2. getAdditionalProperties() → target filters      │  │
│  │    3. ConfigurationAdmin.createFactoryConfiguration() │  │
│  │       → OSGi DS auto-instantiates components          │  │
│  └───────────────────────────────────────────────────────┘  │
│        │                                                    │
│  ┌─────▼───────────────────────────────────────────┐        │
│  │  Auto-created Components (per model instance)   │        │
│  │  ┌──────────┐ ┌──────────┐ ┌──────────┐        │        │
│  │  │Dispatcher│ │DAO(rdbms)│ │Validators│ ...     │        │
│  │  └──────────┘ └──────────┘ └──────────┘        │        │
│  └─────────────────────────────────────────────────┘        │
└─────────────────────────────────────────────────────────────┘
```

---

## Model Tracking System

### How Models Enter the System

There are **two deployment paths** for models:

#### Path 1: File-Based Deployment (ModelDeployer)

**Class:** `hu.blackbelt.judo.services.karaf.model.deployer.ModelDeployer`
**Module:** `judo-services-karaf-model-deployer`

Watches the Karaf `deploy/` directory for `.esm` or `.psm` files using Apache Felix FileInstall.

```
deploy/
  └── northwind.esm  ← Drop model file here
         │
         ▼
  ModelDeployer implements ArtifactInstaller
    │
    ├── install(File)
    │     1. Calculate SHA-1 hash (prevent duplicate processing)
    │     2. Load model: EsmModel or PsmModel
    │     3. Register as OSGi service:
    │        bundleContext.registerService(EsmModel.class, model, model.toDictionary())
    │     4. Post event: "hu/blackbelt/judo/Event/MODEL_CHANGED" (DEPLOY)
    │
    ├── update(File)
    │     1. Compare SHA-1 hash with stored hash
    │     2. If changed: uninstall() then install()
    │     3. If unchanged: skip
    │
    └── uninstall(File)
          1. Unregister OSGi service
          2. Remove hash cache
          3. Post event: MODEL_CHANGED (UNDEPLOY)
```

#### Path 2: Bundle-Based Deployment (ModelBundleTracker)

**Class:** `hu.blackbelt.judo.services.model.bundle.deployer.ModelBundleTracker`
**Module:** `judo-services-model-bundle-deployer`

Scans installed OSGi bundles for embedded models declared via `Judo-Models` manifest header.

```
Bundle JAR
  ├── META-INF/MANIFEST.MF
  │     Judo-Models: Northwind;version=1.0.0
  │
  └── model/
        ├── Northwind-asm.model
        ├── Northwind-measure.model
        ├── Northwind-expression.model
        ├── Northwind-rdbms_hsqldb.model
        ├── Northwind-rdbms_postgresql.model
        ├── Northwind-liquibase_hsqldb.changelog.xml
        ├── Northwind-liquibase_postgresql.changelog.xml
        ├── Northwind-asm2rdbms_hsqldb.model
        ├── Northwind-asm2rdbms_postgresql.model
        └── Northwind-asm2keycloak.model
```

**Flow:**

```
Bundle installed in Karaf
       │
       ▼
ModelBundleTracker
  │
  ├── @Activate: Register BundleCallback with BundleTrackerManager
  │     Filter: bundles with "Judo-Models" manifest header
  │
  ├── ModelRegisterCallback.accept(Bundle)
  │     1. Parse Judo-Models header → Map<name, version>
  │     2. Create BundleModelHolder
  │     3. Load all models from bundle resources:
  │        ┌─────────────────────────────────────────────┐
  │        │ BundleModelHolder loads:                     │
  │        │   - AsmModel (required)                      │
  │        │   - MeasureModel                             │
  │        │   - ExpressionModel                          │
  │        │   - RdbmsModel (per dialect: hsqldb, pg)     │
  │        │   - LiquibaseModel (per dialect)             │
  │        │   - KeycloakModel                            │
  │        │   - TransformationTraces (asm2rdbms, etc.)   │
  │        │   - ScriptOperationBundle                    │
  │        └─────────────────────────────────────────────┘
  │     4. Create BundleModelRegistrations
  │     5. Register each model as OSGi service:
  │        registerService(AsmModel.class, model, model.toDictionary())
  │        registerService(RdbmsModel.class, ...)
  │        registerService(LiquibaseModel.class, ...)
  │        ... etc.
  │     6. Post event: MODEL_CHANGED (DEPLOY)
  │
  └── ModelUnregisterCallback.accept(Bundle)
        1. Retrieve BundleModelHolder
        2. Unregister all model services (reverse order)
        3. Post event: MODEL_CHANGED (UNDEPLOY)
```

### TrackerBasedComponentActivator — The Wiring Engine

**Class:** `hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator<T>`
**Module:** `judo-services-core-osgi`

This is the **master pattern** that makes everything automatic. When a source service (like `AsmModel`) appears, it creates all dependent component configurations.

```java
// Simplified conceptual flow
public class TrackerBasedComponentActivator<T> {

    // Inner class monitors the OSGi registry
    class SourceTracker extends ServiceTracker<T, T> {

        T addingService(ServiceReference<T> ref) {
            String name = ref.getProperty(sourceNamePropertyKey);  // e.g., "Northwind"
            T instance = context.getService(ref);
            install(name, instance, properties);  // Trigger component creation
            return instance;
        }

        void removedService(ServiceReference<T> ref, T instance) {
            String name = ref.getProperty(sourceNamePropertyKey);
            uninstall(name);  // Tear down all created components
        }
    }

    void install(String name, T instance, Dictionary<String, Object> properties) {
        for (TrackerBasedComponentConfigurator<T> configurator : configurators) {
            Collection<String> pids = configurator.getPIDs(instance);
            for (String pid : pids) {
                // Create factory configuration via ConfigurationAdmin
                Map<String, Object> props = configurator.getAdditionalProperties(pid, name, instance, properties);
                props.put("judo.model.name", name);
                registerManagedComponent(pid, name, props);
                // → OSGi DS sees the config and instantiates the component
            }
        }
    }

    void uninstall(String name) {
        // Delete all factory configurations created for this name
        // → OSGi DS deactivates and destroys all components
    }
}
```

### TrackerBasedComponentConfigurator Implementations

Each configurator defines **which components** to create for a given source service:

| Configurator Class | Tracks | Creates Components For |
|---|---|---|
| `DispatcherServiceActivator` | `AsmModel` | Dispatcher, validators, variable resolvers, filestore (~28 PIDs) |
| `RdbmsDaoActivator` | `DataSource` | RdbmsDao, InstanceCollector, RdbmsResolver, QueryFactory, etc. (7 PIDs) |
| `SingleDatasourceRdbmsDaoActivator` | `AsmModel` | Same 7 + SingleDatasourcePersistenceReady |
| `RdbmsCompositeDaoActivator` | `DataSource` | UserManagedWrapperDao (1 PID) |
| `SingleDatasourceRdbmsCompositeDaoActivator` | `AsmModel` | UserManagedWrapperDao (1 PID) |
| `HsqldbComponentActivator` | `AsmModel` | HsqldbDialect, HsqldbMapperFactory, HsqldbParameterMapper |
| `PostgresqlComponentActivator` | `AsmModel` | PostgresqlDialect, PostgresqlMapperFactory, PostgresqlParameterMapper |
| `HsqldbSequenceActivator` | `AsmModel` | HsqldbSequence |
| `PostgresqlSequenceActivator` | `AsmModel` | PostgresqlSequence |
| `CxfSecurityActivator` | `AsmModel` | JudoAuthorizingInterceptor, CORS filter |
| `KeycloakCxfSecurityActivator` | `AsmModel` | KeycloakLoginInterceptor |

### Specialized Trackers

Beyond the activator pattern, several **direct ServiceTrackers** monitor specific service types:

```
FunctionTracker (dispatcher-osgi)
  └─ Tracks: Function services with matching model name
  └─ Binds: operation functions to the dispatcher

ValidatorTracker (dispatcher-osgi)
  └─ Tracks: Validator services with matching model name
  └─ Binds: validators to the dispatcher

OperationCallInterceptorTracker (dispatcher-osgi)
  └─ Tracks: OperationCallInterceptor services
  └─ Binds: pre/post hooks for operations

AsmModelTracker (simple-function-dispatcher)
  └─ Tracks: AsmModel services
  └─ Binds: model to function dispatcher

AuthenticationInterceptorTracker (accessmanager-osgi)
  └─ Tracks: AuthenticationInterceptor services
  └─ Binds: auth interceptors per model
```

### Complete Model Deployment Flow

```
                    ┌──────────────────────┐
                    │  ESM/PSM file dropped │
                    │  or Bundle installed  │
                    └──────────┬───────────┘
                               │
                    ┌──────────▼───────────┐
                    │ ModelDeployer or      │
                    │ ModelBundleTracker    │
                    │ registers services   │
                    └──────────┬───────────┘
                               │
           ┌───────────────────┼────────────────────┐
           │                   │                    │
    ┌──────▼──────┐    ┌──────▼──────┐    ┌────────▼────────┐
    │  AsmModel   │    │ RdbmsModel  │    │ LiquibaseModel  │
    │ registered  │    │ registered  │    │   registered    │
    └──────┬──────┘    └──────┬──────┘    └────────┬────────┘
           │                  │                    │
    ┌──────▼──────────────────┤          ┌─────────▼─────────┐
    │ TrackerBased            │          │ Liquibase Tracker  │
    │ ComponentActivator      │          │ (HSQLDB or PG)     │
    │ detects AsmModel        │          │ creates datasource │
    │                         │          │ + runs migration   │
    │ Creates configs for:    │          └─────────┬─────────┘
    │ ├─ Dispatcher           │                    │
    │ ├─ CXF Interceptors     │          ┌─────────▼─────────┐
    │ ├─ Security Filters     │          │ DataSource created │
    │ ├─ Validators           │          │ Schema initialized │
    │ └─ Variable Resolvers   │          └─────────┬─────────┘
    └──────┬──────────────────┘                    │
           │                             ┌─────────▼─────────┐
           │                             │ TrackerBased       │
           │                             │ ComponentActivator │
           │                             │ detects DataSource │
           │                             │                    │
           │                             │ Creates configs:   │
           │                             │ ├─ RdbmsDAO        │
           │                             │ ├─ InstanceCollect │
           │                             │ ├─ RdbmsResolver   │
           │                             │ ├─ QueryFactory    │
           │                             │ ├─ SelectExecutor  │
           │                             │ ├─ ModifyExecutor  │
           │                             │ └─ CompositeDAO    │
           │                             └─────────┬─────────┘
           │                                       │
           └───────────────┬───────────────────────┘
                           │
                ┌──────────▼──────────┐
                │ All services wired  │
                │ REST API is LIVE    │
                │                     │
                │ JudoApplicationReady│
                │ service registered  │
                └─────────────────────┘
```

---

## Service Tracking & Data Access (DAO Layer)

### DAO Architecture Overview

The data access layer is built in **three tiers**, each created dynamically per model:

```
┌──────────────────────────────────────────────────────┐
│                   Dispatcher                          │
│  Uses DAO with filter: (type=composite)              │
└──────────────────────┬───────────────────────────────┘
                       │
┌──────────────────────▼───────────────────────────────┐
│          UserManagedWrappedDao (type=composite)       │
│  Module: judo-services-dao-compose                    │
│  Adds: user/tenant context, security wrapping        │
│  References: DAO (type=rdbms)                        │
└──────────────────────┬───────────────────────────────┘
                       │
┌──────────────────────▼───────────────────────────────┐
│              RdbmsDAOImpl (type=rdbms)                │
│  Module: judo-services-dao-rdbms-osgi                │
│  References:                                         │
│  ┌─────────────────┐  ┌──────────────────────┐       │
│  │InstanceCollector│  │SelectStatementExecutor│      │
│  └────────┬────────┘  └──────────┬───────────┘       │
│  ┌────────▼────────┐  ┌──────────▼───────────┐       │
│  │  RdbmsResolver  │  │ModifyStatementExecutor│      │
│  └────────┬────────┘  └──────────┬───────────┘       │
│  ┌────────▼──────────────────────▼───────────┐       │
│  │           QueryFactory                     │      │
│  │              │                             │      │
│  │     ┌────────▼────────┐                    │      │
│  │     │   RdbmsBuilder  │                    │      │
│  │     │   (SQL gen)     │                    │      │
│  │     └────────┬────────┘                    │      │
│  │     ┌────────▼────────┐                    │      │
│  │     │    Dialect       │ ← HsqldbDialect   │      │
│  │     │ (DB-specific SQL)│   or PgDialect    │      │
│  │     └─────────────────┘                    │      │
│  └────────────────────────────────────────────┘      │
└──────────────────────────────────────────────────────┘
                       │
              ┌────────▼────────┐
              │   DataSource    │
              │  (HSQLDB / PG)  │
              └─────────────────┘
```

### Component Details

#### Tier 1: Composite DAO (judo-services-dao-compose)

**UserManagedWrapperDaoComponent** wraps the raw RDBMS DAO with user context:

```java
// Simplified
@Component(configurationPolicy = REQUIRE)
public class UserManagerdWrapperDaoComponent {
    @Reference DAO dao;                    // filter: (type=rdbms)
    @Reference Context context;
    @Reference IdentifierProvider identifierProvider;
    @Reference(OPTIONAL) UserManager<String> userManager;  // dynamic binding

    @Activate
    void activate(Config config) {
        wrappedDao = new UserManagedWrappedDao(dao, context, identifierProvider, userManager);
        // Register as DAO with type=composite
        registration = bundleContext.registerService(DAO.class, wrappedDao,
            props("type", "composite", "judo.model.name", modelName));
    }
}
```

#### Tier 2: RDBMS DAO Components (judo-services-dao-rdbms-osgi)

7 components are created per DataSource:

| Component | Service Interface | Purpose |
|---|---|---|
| `RdbmsDaoComponent` | `DAO` (type=rdbms) | Core CRUD operations via `RdbmsDAOImpl` |
| `RdbmsInstanceCollectorComponent` | `InstanceCollector` | Maps DB rows → entity graphs |
| `RdbmsResolverComponent` | `RdbmsResolver` | Maps ASM metadata → RDBMS schema (table/column names) |
| `QueryFactoryComponent` | `QueryFactory` | Builds typed queries from ASM + Expression models |
| `SelectStatementExecutorComponent` | `SelectStatementExecutor` | Executes SELECT queries (configurable `chunkSize=1000`) |
| `ModifyStatementExecutorComponent` | `ModifyStatementExecutor` | Executes INSERT/UPDATE/DELETE |
| `RdbmsBuilderComponent` | `RdbmsBuilder` | Generates SQL from ASM/RDBMS models using Dialect |

#### Tier 3: Dialect-Specific Components

Created per AsmModel by `HsqldbComponentActivator` or `PostgresqlComponentActivator`:

| Component | Service | HSQLDB Impl | PostgreSQL Impl |
|---|---|---|---|
| Dialect | `Dialect` | `HsqldbDialect` | `PostgresqlDialect` |
| MapperFactory | `MapperFactory` | `HsqldbMapperFactory` | `PostgresqlMapperFactory` |
| ParameterMapper | `RdbmsParameterMapper` | `HsqldbRdbmsParameterMapper` | `PostgresqlRdbmsParameterMapper` |
| Sequence | `Sequence` | `HsqldbRdbmsSequence` | `PostgresqlRdbmsSequence` |

### Service Wiring via LDAP Filters

All services are wired using **LDAP target filters** on the `judo.model.name` property:

```
Dispatcher
  └─ dao.target = (&(judo.model.name=Northwind)(type=composite))
        │
        ▼
UserManagedWrappedDao (type=composite, judo.model.name=Northwind)
  └─ dao.target = (&(judo.model.name=Northwind)(type=rdbms))
        │
        ▼
RdbmsDAOImpl (type=rdbms, judo.model.name=Northwind)
  ├─ asmModel.target = (name=Northwind)
  ├─ instanceCollector.target = (judo.model.name=Northwind)
  ├─ selectStatementExecutor.target = (judo.model.name=Northwind)
  └─ modifyStatementExecutor.target = (judo.model.name=Northwind)
```

### Key Configuration Properties

| Property | Default | Description |
|---|---|---|
| `optimisticLockEnabled` | `true` | Enable optimistic locking |
| `chunkSize` | `1000` | Batch query result fetch size |
| `maximumRecursionCount` | `3` | Max nested relationship traversal |
| `userManagerEnabled` | `true` | Enable user context wrapping |

---

## Liquibase Schema Migration

### Overview

When a `LiquibaseModel` service appears in the OSGi registry, the persistence layer:
1. Creates or connects to a database
2. Runs the Liquibase changelog to create/update the schema
3. Validates model compatibility (prevents schema drift)
4. Stores model versions for future compatibility checks
5. Signals readiness via marker services

**Important:** No component calls another directly. Everything is triggered through **OSGi ConfigurationAdmin factory configurations** and **OSGi service registration events**. Each step creates a config or registers a service, which causes OSGi Declarative Services to instantiate the next component.

### Key Classes

| Class | Module | Purpose |
|---|---|---|
| `LiquibaseModelTrackerWithPrehook` | `judo-services-persistence` | Abstract base: creates prehook configurations |
| `LiquibaseModelDataSourcePrehook` | `judo-services-persistence` | Core: executes Liquibase when DataSource is created |
| `LiquibaseVersionUpdate` | `judo-services-persistence` | Utility: runs Liquibase changelog against a connection |
| `ModelStoreVersionSaveTracker` | `judo-services-persistence` | Tracks ESM/PSM/ASM models and saves to model store |
| `RetryUtil` | `judo-services-persistence` | Creates Resilience4j retry registries |
| `SchemaIsReady` | `judo-services-persistence` | Marker interface: schema initialization complete |
| `PersistenceReady` | `judo-services-persistence` | Marker interface: datasource wrapped and ready |
| `SingleDatasourcePersistenceReadyComponent` | `judo-services-persistence` | Bridges PersistenceReady for single-DS mode |
| `LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker` | `judo-services-persistence-hsqldb` | HSQLDB: creates embedded server + datasource |
| `ModelDataSourceHsqldbInitTracker` | `judo-services-persistence-hsqldb` | HSQLDB: creates managed datasource after schema ready |
| `HsqldbPersistenceIsReadyRegistratorComponent` | `judo-services-persistence-hsqldb` | HSQLDB: bridges SchemaIsReady → PersistenceReady |
| `LiquibaseModelToPostgresqlDatabaseServiceTracker` | `judo-services-persistence-postgresql` | PostgreSQL: connects to external DB + creates datasource |
| `ModelDataSourcePostgresqlInitTracker` | `judo-services-persistence-postgresql` | PostgreSQL: init functions + managed datasource |
| `PostgresqlPersistenceIsReadyRegistratorComponent` | `judo-services-persistence-postgresql` | PostgreSQL: bridges SchemaIsReady → PersistenceReady |
| `PostgresqlConnectionTester` | `judo-services-persistence-postgresql` | Tests PG connection before schema ops |

### How Liquibase Is Triggered — The PAX-JDBC PreHook Pattern

The key mechanism that connects DataSource creation to Liquibase execution is the **PAX-JDBC PreHook** pattern. Understanding this is essential:

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     PAX-JDBC PreHook Mechanism                          │
│                                                                         │
│  PAX-JDBC is an OSGi library that creates javax.sql.DataSource services │
│  from ConfigurationAdmin configurations. It supports a "preHook"        │
│  property that names a PreHook service to call BEFORE the DataSource    │
│  is made available.                                                     │
│                                                                         │
│  1. A ConfigurationAdmin config is created with:                        │
│       ops4j.preHook = "hsqldb-Northwind"                               │
│                                                                         │
│  2. PAX-JDBC sees this config, creates a JDBC connection pool           │
│                                                                         │
│  3. PAX-JDBC looks for an OSGi service implementing PreHook             │
│     whose PreHook.KEY_NAME matches "hsqldb-Northwind"                  │
│                                                                         │
│  4. PAX-JDBC calls preHook.prepare(DataSource) BEFORE registering       │
│     the DataSource as an OSGi service                                   │
│                                                                         │
│  5. Inside prepare(), Liquibase runs and creates/updates the schema     │
│                                                                         │
│  6. Only AFTER prepare() returns does the DataSource become available    │
│     in the OSGi registry for other components to use                    │
│                                                                         │
│  This guarantees: schema exists BEFORE any DAO tries to use the DB      │
└─────────────────────────────────────────────────────────────────────────┘
```

### Step-by-Step Trigger Chain (HSQLDB)

Here is every step, showing **what triggers what** and the exact OSGi annotations:

#### Step 1: LiquibaseModel Service Appears

When a model bundle is deployed, `BundleModelRegistrations` registers a `LiquibaseModel` as an OSGi service with properties like `name=Northwind`, `version=1.0.0`.

#### Step 2: LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker Detects It

```java
// Exact annotations from source:
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker.Config.class)
public class LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker
    extends LiquibaseModelTrackerWithPrehook {

    @ObjectClassDefinition()
    public @interface Config {
        @AttributeDefinition(type = AttributeType.BOOLEAN)
        boolean ignoreVersionCheck() default false;

        @AttributeDefinition()
        int schemaRetryMaxAttempts() default 1000;

        @AttributeDefinition()
        boolean schemaRetryExponentialBackoff() default true;

        @AttributeDefinition()
        long schemaRetryWaitDuration() default 1000L;
    }

    @Reference
    ConfigurationAdmin configAdmin;

    @Activate
    protected void activate(Config config, ComponentContext componentContext, Map<String, Object> props) {
        // Stores config values, then opens the ServiceTracker for LiquibaseModel
        openTracker(componentContext.getBundleContext());
    }
}
```

**What triggers it:** OSGi DS instantiates this component because `configurationPolicy = REQUIRE` and a matching config exists (created during platform startup). The `openTracker()` call starts monitoring for `LiquibaseModel` services.

**When a LiquibaseModel service appears**, the inherited `AbstractModelTracker` calls `install(LiquibaseModel)`:

```java
@Override
public void install(LiquibaseModel liquibaseModel) {
    // 1. Create HSQLDB server + datasource configuration
    createHsqldbServerConfigurations(liquibaseModel);
    // 2. Create the PreHook configuration (inherited from parent)
    createPrehookConfiguration(bundle, configAdmin, liquibaseModel, "hsqldb",
        ignoreVersionCheck, schemaRetryMaxAttempts,
        schemaRetryExponentialBackoff, schemaRetryWaitDuration);
    portNumber++;  // Next model gets a different port
}
```

#### Step 3: Two ConfigurationAdmin Configs Are Created

**Config A — HSQLDB Server + DataSource:**

```
Factory PID: "hu.blackbelt.judo.services.hsqldb.server.HsqldbServer"
Properties:
  dataSourceName          = "hsqldb-Northwind"
  databaseName            = "Northwind-1.0.0"
  databasePath            = "hsqldb/Northwind-1.0.0/1679000000000/db"
  port                    = 30000   (incremented per model)
  pax-jdbc.ops4j.preHook  = "hsqldb-Northwind"        ← THIS LINKS TO THE PREHOOK
  pax-jdbc.osgi.jdbc.driver.name = "org.hsqldb.hsqldb-native"
  pax-jdbc.url            = "jdbc:hsqldb:hsql://localhost:30000/Northwind-1.0.0"
  pax-jdbc.databaseName   = "Northwind-1.0.0"
  pax-jdbc.user           = "sa"
  pax-jdbc.judo.model.name = "Northwind"
```

**Config B — LiquibaseModelDataSourcePrehook:**

```
Factory PID: "hu.blackbelt.judo.services.persistence.LiquibaseModelDataSourcePrehook"
Properties:
  PreHook.KEY_NAME                  = "hsqldb-Northwind"  ← MATCHES THE DATASOURCE CONFIG
  dialect                           = "hsqldb"
  ignoreVersionCheck                = false
  schemaRetryMaxAttempts            = 1000
  schemaRetryExponentialBackoff     = true
  schemaRetryWaitDuration           = 1000
  modelStoreInitScriptBundleSymbolicName = <bundle symbolic name>
  rdbmsModel.target                 = "(name=Northwind)"           ← @Reference filter
  liquibaseModel.target             = "(name=Northwind)"           ← @Reference filter
  liquibaseDatabaseSupplier.target  = "(name=Northwind)"           ← @Reference filter
```

#### Step 4: OSGi Instantiates LiquibaseModelDataSourcePrehook

Because Config B was created, OSGi DS instantiates the prehook component:

```java
// Exact annotations from source:
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
public class LiquibaseModelDataSourcePrehook implements PreHook {

    @Reference
    private LiquibaseModel liquibaseModel;    // filtered by (name=Northwind)

    @Reference
    private RdbmsModel rdbmsModel;            // filtered by (name=Northwind)

    @Reference
    private LiquibaseExecutor liquibaseExecutor;

    @Reference
    ConfigurationAdmin configAdmin;

    @Activate
    public void activate(ComponentContext contextPar) {
        // Extracts config: dialect, ignoreVersionCheck, retry settings
        // Creates RetryRegistry via RetryUtil.createRetryRegistry()
    }

    @Deactivate
    public void deactivate() {
        // Unregisters SchemaIsReady service
        // Cancels pending CompletableFuture retry tasks
    }
}
```

**What triggers it:** OSGi DS sees the factory configuration, resolves all `@Reference` dependencies (LiquibaseModel, RdbmsModel, LiquibaseExecutor, ConfigurationAdmin), and calls `activate()`.

The component now exists but **does nothing yet** — it sits and waits. It implements `PreHook`, so PAX-JDBC will call it.

#### Step 5: PAX-JDBC Creates DataSource and Calls PreHook

When Config A (the HSQLDB server config) is processed:
1. PAX-JDBC starts an embedded HSQLDB server on port 30000
2. PAX-JDBC creates a connection pool / DataSource
3. PAX-JDBC reads the `ops4j.preHook = "hsqldb-Northwind"` property
4. PAX-JDBC finds the `PreHook` service with `PreHook.KEY_NAME = "hsqldb-Northwind"`
5. PAX-JDBC calls `prepare(DataSource)` **before** registering the DataSource as a service

#### Step 6: LiquibaseModelDataSourcePrehook.prepare() Executes

This is the heart of the migration. Here's the exact logic:

```java
@Override
public void prepare(DataSource dataSource) throws SQLException {
    // Get a JDBC connection and Liquibase Database handle
    Connection connection = dataSource.getConnection();
    Database database = DatabaseFactory.getInstance()
        .findCorrectDatabaseImplementation(new JdbcConnection(connection));

    if (ignoreVersionCheck) {
        // ══════════════════════════════════════════════════════════
        // FAST PATH: Just run migrations, no compatibility check
        // ══════════════════════════════════════════════════════════
        LiquibaseVersionUpdate.executeModel(liquibaseModel, database);
        schemaIsReady();  // Register SchemaIsReady marker service
        return;
    }

    // ══════════════════════════════════════════════════════════════
    // SAFE PATH (DEFAULT): Version check + compatibility validation
    // ══════════════════════════════════════════════════════════════

    // 1. Create JUDO_MODEL_VERSIONS table (if not exists)
    executeLiquibaseScript(database,
        "liquibase/" + dialect + "-model-store-changelog.xml",
        modelStoreInitScriptBundle,
        Map.of("table-name", "JUDO_MODEL_VERSIONS"));

    // 2. Create ModelStoreRepository to query/store model versions
    ModelStoreRepository modelStoreRepository =
        new ModelStoreRepository(dataSource, "JUDO_MODEL_VERSIONS");

    // 3. Check if this model already has a version in the DB
    Optional<ModelVersion> latestVersion =
        modelStoreRepository.getLatestVersion(liquibaseModel.getName());

    if (latestVersion.isEmpty()) {
        // ────────────────────────────────────────────────────
        // FIRST DEPLOYMENT: Execute migrations + store version
        // ────────────────────────────────────────────────────
        LiquibaseVersionUpdate.executeModel(liquibaseModel, database);

        // Store the RDBMS model definition (for future compatibility checks)
        ByteArrayOutputStream rdbmsBytes = new ByteArrayOutputStream();
        rdbmsModel.saveRdbmsModel(rdbmsBytes);
        modelStoreRepository.addVersion(ModelVersion.builder()
            .name(liquibaseModel.getName())
            .type("rdbms")
            .version(liquibaseModel.getVersion())
            .data(rdbmsBytes.toByteArray())
            .build());

        // Store the Liquibase model definition
        ByteArrayOutputStream liqBytes = new ByteArrayOutputStream();
        liquibaseModel.saveLiquibaseModel(liqBytes);
        modelStoreRepository.addVersion(ModelVersion.builder()
            .name(liquibaseModel.getName())
            .type("liquibase")
            .version(liquibaseModel.getVersion())
            .data(liqBytes.toByteArray())
            .build());

        // Create tracker to save ESM/PSM/ASM models when they appear
        createModelStoreVersionSaveTrackerConfiguration(liquibaseModel.getVersion());

        schemaIsReady();

    } else {
        // ────────────────────────────────────────────────────
        // SUBSEQUENT DEPLOYMENT: Compatibility check with retry
        // ────────────────────────────────────────────────────
        Retry retry = retryRegistry.retry("Waiting for compatible schema model");
        RetryUtil.registerLogEventHandlers(retry);

        Runnable task = Retry.decorateRunnable(retry, () -> {
            checkModelIsIdentical(modelStoreRepository);
            // ↑ throws IllegalStateException if models differ
            //   Resilience4j retries on IllegalStateException
        });

        CompletableFuture<Void> future = CompletableFuture
            .runAsync(task)
            .whenComplete((v, exception) -> {
                if (exception != null) {
                    log.error("Schema compatibility check FAILED after all retries");
                } else {
                    schemaIsReady();
                }
            });

        pendingFutures.add(future);  // Track for cleanup on deactivate
    }
}
```

**The `checkModelIsIdentical()` method:**

```java
private void checkModelIsIdentical(ModelStoreRepository modelStoreRepository) {
    // Load the RDBMS model that was stored during first deployment
    Optional<ModelVersion> storedVersion =
        modelStoreRepository.getLatestVersion(liquibaseModel.getName(), "rdbms");

    if (storedVersion.isEmpty()) {
        throw new IllegalStateException("No stored RDBMS model found");
    }

    // Deserialize the stored model
    RdbmsModel storedRdbmsModel = RdbmsModel.loadRdbmsModel(
        new ByteArrayInputStream(storedVersion.get().getData()));

    // Compare with current model
    boolean identical = CheckRdbmsModelCompatibility.isRdbmsModelIdentical(
        storedRdbmsModel, rdbmsModel);

    if (!identical) {
        throw new IllegalStateException(
            RED + "RDBMS model has changed! Schema migration required." + RESET);
        // ↑ Resilience4j catches this and retries
        //   (useful in cluster deployments where another node may be migrating)
    }
}
```

**Why retry?** In a clustered environment, another node might be performing the migration. The retry loop waits for the stored model to match the current model, which happens after the other node completes its migration and updates `JUDO_MODEL_VERSIONS`.

#### Step 7: SchemaIsReady Service Is Registered

```java
private void schemaIsReady() {
    Dictionary<String, Object> props = new Hashtable<>();
    props.put("judo.model.name", liquibaseModel.getName());  // e.g., "Northwind"

    schemaIsReadyRegistration = componentContext.getBundleContext().registerService(
        SchemaIsReady.class,
        new SchemaIsReady() {},   // Anonymous implementation of marker interface
        props);
}
```

`SchemaIsReady` is an **empty marker interface**:
```java
public interface SchemaIsReady {
}
```

This registration triggers the next step in the chain.

#### Step 8: PAX-JDBC Finishes — DataSource Is Now Available

After `prepare()` returns, PAX-JDBC registers the `DataSource` as an OSGi service with properties including `judo.model.name = "Northwind"`.

#### Step 9: ModelDataSourceHsqldbInitTracker Detects the DataSource

```java
// Exact annotations from source:
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
public class ModelDataSourceHsqldbInitTracker {

    @Reference
    ConfigurationAdmin configAdmin;

    @Reference
    ManagedDatasourceFactory managedDatasourceFactory;

    @Activate
    protected void activate(ComponentContext contextPar) {
        // Creates and opens ModelDataSourceTracker (inner ServiceTracker<DataSource>)
    }

    // Inner class:
    public class ModelDataSourceTracker extends ServiceTracker<DataSource, DataSource> {
        public DataSource addingService(ServiceReference<DataSource> serviceReference) {
            String modelName = serviceReference.getProperty("judo.model.name");
            if (modelName != null) {
                DataSource ds = super.addingService(serviceReference);
                install(modelName, ds);
                return ds;
            }
            return null;
        }

        public void removedService(ServiceReference<DataSource> ref, DataSource service) {
            uninstall(modelName, service);
            super.removedService(ref, service);
        }
    }
}
```

**What triggers it:** The `ServiceTracker<DataSource>` fires `addingService()` when PAX-JDBC registers the DataSource.

#### Step 10: install() Creates Managed DataSource + Readiness Config

```java
public void install(String modelName, DataSource dataSource) {
    // 1. Wrap DataSource with managed transaction support
    addDatasources(modelName, dataSource);
    // 2. Create readiness registrator config
    createHsqldbSchemaIsReadyConfigurations(modelName);
}

private synchronized void addDatasources(String modelName, DataSource dataSource) {
    // Register the DataSource as a new OSGi service with managed properties
    Dictionary<String, Object> props = new Hashtable<>();
    props.put("managed.datasource.name", modelName);
    props.put("managed.datasource.dialect", "hsqldb");
    props.put("dao.datasource.name", modelName);
    props.put("dao.datasource.dialect", "hsqldb");

    ServiceRegistration<DataSource> reg = componentContext.getBundleContext()
        .registerService(DataSource.class, dataSource, props);
    managedDatasourceRegistrations.put(modelName, reg);
}

private void createHsqldbSchemaIsReadyConfigurations(String modelName) {
    // Factory PID: HsqldbPersistenceIsReadyRegistratorComponent
    Configuration config = configAdmin.createFactoryConfiguration(
        HsqldbPersistenceIsReadyRegistratorComponent.class.getName(), "?");
    Dictionary<String, Object> props = new Hashtable<>();
    props.put("judo.model.name", modelName);
    props.put("SchemaIsReady.target", "(judo.model.name=" + modelName + ")");
    config.update(props);
}
```

#### Step 11: HsqldbPersistenceIsReadyRegistratorComponent Activates

```java
// Exact annotations from source:
@Component(configurationPolicy = ConfigurationPolicy.REQUIRE)
public class HsqldbPersistenceIsReadyRegistratorComponent {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    SchemaIsReady schemaIsReady;  // target filter: (judo.model.name=Northwind)

    @Activate
    protected void activate(ComponentContext componentContext) {
        // Register PersistenceReady marker service
        Dictionary<String, Object> props = /* copy from componentContext */;
        registration = componentContext.getBundleContext().registerService(
            PersistenceReady.class, new PersistenceReady() {}, props);
    }

    @Deactivate
    protected void deactivate() {
        registration.unregister();
    }
}
```

**What triggers it:** OSGi DS creates this component because:
1. A factory configuration was created (Step 10)
2. The `@Reference SchemaIsReady` is satisfied (Step 7 registered it)
3. The target filter `(judo.model.name=Northwind)` matches

`PersistenceReady` is another **empty marker interface**:
```java
public interface PersistenceReady {
}
```

#### Step 12: DAO Components Can Now Activate

With the managed `DataSource` service and `PersistenceReady` marker both available, the `TrackerBasedComponentActivator` tracking `DataSource` fires and creates all DAO components (see [DAO Layer section](#service-tracking--data-access-dao-layer)).

### Full HSQLDB Trigger Chain Diagram

```
LiquibaseModel registered as OSGi service (name=Northwind)
       │
       │  [OSGi ServiceTracker fires]
       ▼
┌─────────────────────────────────────────────────────────────┐
│  LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker         │
│  @Component(immediate=true, configurationPolicy=REQUIRE)     │
│                                                              │
│  install(LiquibaseModel) is called by AbstractModelTracker   │
│                                                              │
│  Creates 2 ConfigurationAdmin factory configs:               │
│  ┌────────────────────────────────────────────────────┐      │
│  │ Config A: HsqldbServer                             │      │
│  │   dataSourceName = "hsqldb-Northwind"              │      │
│  │   port = 30000                                     │      │
│  │   url = "jdbc:hsqldb:hsql://localhost:30000/..."   │      │
│  │   ops4j.preHook = "hsqldb-Northwind"  ◄── KEY!    │      │
│  └────────────────────────────────────────────────────┘      │
│  ┌────────────────────────────────────────────────────┐      │
│  │ Config B: LiquibaseModelDataSourcePrehook          │      │
│  │   PreHook.KEY_NAME = "hsqldb-Northwind" ◄── MATCH │      │
│  │   dialect = "hsqldb"                               │      │
│  │   rdbmsModel.target = "(name=Northwind)"           │      │
│  │   liquibaseModel.target = "(name=Northwind)"       │      │
│  └────────────────────────────────────────────────────┘      │
└──────────────────────────┬──────────────────────────────────┘
                           │
        ┌──────────────────┼──────────────────┐
        │ [OSGi DS]        │ [OSGi DS]        │
        ▼                  ▼                  │
┌───────────────┐  ┌──────────────────────┐   │
│ HSQLDB Server │  │ LiquibaseModel       │   │
│ starts on     │  │ DataSourcePrehook    │   │
│ port 30000    │  │ component created    │   │
└───────┬───────┘  │ (implements PreHook) │   │
        │          └──────────┬───────────┘   │
        │                     │               │
        │ [PAX-JDBC sees      │               │
        │  HsqldbServer       │               │
        │  config with        │               │
        │  preHook property]  │               │
        ▼                     │               │
┌───────────────────────┐     │               │
│ PAX-JDBC creates      │     │               │
│ DataSource (HSQLDB)   │     │               │
│                       │     │               │
│ Finds PreHook service │◄────┘               │
│ matching KEY_NAME     │                     │
│                       │                     │
│ Calls prepare(DS)     │                     │
│ ┌───────────────────┐ │                     │
│ │ INSIDE prepare(): │ │                     │
│ │                   │ │                     │
│ │ 1. Create table   │ │                     │
│ │    JUDO_MODEL_    │ │                     │
│ │    VERSIONS       │ │                     │
│ │                   │ │                     │
│ │ 2. Check if model │ │                     │
│ │    version exists │ │                     │
│ │                   │ │                     │
│ │ 3a. First deploy: │ │                     │
│ │   - Run Liquibase │ │                     │
│ │   - Store models  │ │                     │
│ │   - Create        │ │                     │
│ │     VersionSave   │ │                     │
│ │     Tracker config│ │                     │
│ │                   │ │                     │
│ │ 3b. Subsequent:   │ │                     │
│ │   - Compatibility │ │                     │
│ │     check (retry) │ │                     │
│ │                   │ │                     │
│ │ 4. Register       │ │                     │
│ │    SchemaIsReady  │──┼── SchemaIsReady    │
│ │    marker service │ │   (judo.model.name  │
│ └───────────────────┘ │    =Northwind)      │
│                       │         │           │
│ prepare() returns     │         │           │
│                       │         │           │
│ PAX-JDBC registers    │         │           │
│ DataSource as OSGi    │         │           │
│ service               │         │           │
└───────────┬───────────┘         │           │
            │                     │           │
            │ [ServiceTracker]    │           │
            ▼                     │           │
┌────────────────────────────┐    │           │
│ ModelDataSourceHsqldb      │    │           │
│ InitTracker                │    │           │
│                            │    │           │
│ install(modelName, DS):    │    │           │
│ 1. Register managed DS     │    │           │
│    with properties:        │    │           │
│    managed.datasource.name │    │           │
│    dao.datasource.name     │    │           │
│    dao.datasource.dialect  │    │           │
│                            │    │           │
│ 2. Create factory config:  │    │           │
│    HsqldbPersistence       │    │           │
│    IsReadyRegistrator      │    │           │
│    Component               │    │           │
└────────────┬───────────────┘    │           │
             │                    │           │
             │ [OSGi DS creates   │           │
             │  component when    │           │
             │  config + deps OK] │           │
             ▼                    │           │
┌────────────────────────────┐    │           │
│ HsqldbPersistenceIsReady   │    │           │
│ RegistratorComponent       │    │           │
│                            │    │           │
│ @Reference                 │    │           │
│ SchemaIsReady schemaIsReady│◄───┘           │
│   (satisfied!)             │                │
│                            │                │
│ @Activate:                 │                │
│ Register PersistenceReady  │                │
│ marker service             │                │
│   (judo.model.name=        │                │
│    Northwind)              │                │
└────────────┬───────────────┘                │
             │                                │
             ▼                                │
┌────────────────────────────┐                │
│ PersistenceReady +         │                │
│ Managed DataSource         │                │
│ BOTH available             │                │
│                            │                │
│ TrackerBasedComponent      │                │
│ Activator detects DS       │                │
│ → Creates DAO components   │                │
│ → Dispatcher wires up      │                │
│ → REST API goes LIVE       │                │
└────────────────────────────┘
```

### PostgreSQL Trigger Chain — Differences from HSQLDB

The PostgreSQL flow adds two unique steps:

#### Difference 1: Async Connection Testing Before Config Creation

```java
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = LiquibaseModelToPostgresqlDatabaseServiceTracker.Config.class)
public class LiquibaseModelToPostgresqlDatabaseServiceTracker
    extends LiquibaseModelTrackerWithPrehook {

    @ObjectClassDefinition()
    public @interface Config {
        boolean ignoreVersionCheck() default false;
        // PostgreSQL has TWO sets of retry configs:
        int databaseRetryMaxAttempts() default 1000;       // For connection testing
        boolean databaseRetryExponentialBackoff() default true;
        long databaseRetryWaitDuration() default 1000L;
        int schemaRetryMaxAttempts() default 1000;          // For schema compatibility
        boolean schemaRetryExponentialBackoff() default true;
        long schemaRetryWaitDuration() default 1000L;
    }

    @Override
    public void install(LiquibaseModel liquibaseModel) {
        // ASYNC: Test connection first, only create configs on success
        Retry retry = retryRegistry.retry("waiting for postgresql");

        Runnable task = Retry.decorateRunnable(retry, () -> {
            PostgresqlConnectionTester.testConnection(url, user, password);
            // ↑ throws ConnectException if DB unreachable → Resilience4j retries
        });

        CompletableFuture.runAsync(task).whenComplete((v, exception) -> {
            if (exception == null) {
                // Connection OK → now create configs (same as HSQLDB pattern)
                createPrehookConfiguration(bundle, configAdmin, liquibaseModel,
                    "postgresql", ignoreVersionCheck, ...);
                createPostgresqlConfigurations(liquibaseModel);
            } else {
                log.error("Cannot connect to PostgreSQL after all retries");
            }
        });
    }
}
```

The PostgreSQL datasource config uses a different Factory PID:
```
Factory PID: "org.ops4j.datasource"  (standard PAX-JDBC config)
Properties:
  dataSourceName          = "postgresql-Northwind"
  ops4j.preHook           = "postgresql-Northwind"
  osgi.jdbc.driver.name   = "PostgreSQL JDBC Driver"
  judo.model.name         = "Northwind"
  url                     = "jdbc:postgresql://localhost:5432/northwind"
  user                    = "postgres"
  password                = "***"
```

#### Difference 2: PostgreSQL Init Changelog After DataSource

```java
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
public class ModelDataSourcePostgresqlInitTracker {

    @Reference
    LiquibaseExecutor liquibaseExecutor;

    @Reference
    ManagedDatasourceFactory managedDatasourceFactory;

    @Reference
    ConfigurationAdmin configAdmin;

    public void install(String modelName, DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            // PostgreSQL-specific: create UUID aggregate functions FIRST
            liquibaseExecutor.executeLiquibaseScript(
                connection,
                "liquibase/postgresql-init-changelog.xml",
                componentContext.getBundleContext().getBundle());

            // Then same as HSQLDB: wrap + register ready
            addDatasources(modelName, dataSource);
            createPostgresqlSchemaIsReadyConfigurations(modelName);
        }
    }
}
```

The `postgresql-init-changelog.xml` creates helper functions:
```sql
-- Required because PostgreSQL has no built-in MIN/MAX for UUID type
CREATE OR REPLACE FUNCTION min_uuid(uuid, uuid) RETURNS uuid AS $$
  SELECT CASE WHEN $1 < $2 THEN $1 ELSE COALESCE($2, $1) END;
$$ LANGUAGE SQL;

CREATE AGGREGATE min(uuid) (SFUNC = min_uuid, STYPE = uuid);

CREATE OR REPLACE FUNCTION max_uuid(uuid, uuid) RETURNS uuid AS $$
  SELECT CASE WHEN $1 > $2 THEN $1 ELSE COALESCE($2, $1) END;
$$ LANGUAGE SQL;

CREATE AGGREGATE max(uuid) (SFUNC = max_uuid, STYPE = uuid);
```

### LiquibaseVersionUpdate — The Execution Engine

```java
// Simplified execution flow
public class LiquibaseVersionUpdate {

    static void executeModel(LiquibaseModel model, DataSource dataSource) {
        synchronized (dataSource) {  // Prevent concurrent execution
            Connection connection = dataSource.getConnection();
            Database database = DatabaseFactory.getInstance()
                .findCorrectDatabaseImplementation(new JdbcConnection(connection));

            // Load changelog from LiquibaseModel's resource stream
            ResourceAccessor accessor = new ClassLoaderResourceAccessor() {
                @Override
                public List<Resource> getAll(String path) {
                    // Resolve from LiquibaseModel's XML stream
                    return model.getResourceAsStream(path);
                }
            };

            Liquibase liquibase = new Liquibase("changelog.xml", accessor, database);
            liquibase.update(null);  // Apply all changesets
        }
    }
}
```

### RetryUtil — Resilience4j Configuration

```java
public class RetryUtil {

    public static RetryRegistry createRetryRegistry(
            int maxAttempts, long waitDuration, boolean exponentialBackoff) {

        RetryConfig.Builder builder = RetryConfig.custom()
            .maxAttempts(maxAttempts)
            .retryExceptions(IllegalStateException.class);  // Only retry on this

        if (exponentialBackoff) {
            builder.intervalFunction(
                IntervalFunction.ofExponentialBackoff(waitDuration));
        } else {
            builder.waitDuration(Duration.ofMillis(waitDuration));
        }

        return RetryRegistry.of(builder.build());
    }

    public static void registerLogEventHandlers(Retry retry) {
        retry.getEventPublisher()
            .onRetry(event -> log.warn("Retry attempt #{}", event.getNumberOfRetryAttempts()))
            .onError(event -> log.error("Retry failed after {} attempts", event.getNumberOfRetryAttempts()))
            .onSuccess(event -> log.info("Retry succeeded after {} attempts", event.getNumberOfRetryAttempts()));
    }
}
```

### Model Version Storage

The `ModelStoreVersionSaveTracker` monitors for model services and stores them:

```java
@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
public class ModelStoreVersionSaveTracker {

    @Reference
    DataSource dataSource;  // target filter: (judo.model.name=Northwind)

    @Activate
    public void activate(ComponentContext componentContext) {
        // Config properties: version, table, name, trackedModelTypes
        // Creates ModelServiceTracker that monitors ESM/PSM/ASM services
        // Filter: (&(|(objectClass=EsmModel)(objectClass=PsmModel)(objectClass=AsmModel))
        //           (version=1.0.0)(name=Northwind))
    }

    // Inner class:
    public class ModelServiceTracker extends ServiceTracker {
        public Object addingService(ServiceReference ref) {
            Object instance = super.addingService(ref);
            saveModel(ref);  // Persist model to DB
            return instance;
        }
    }

    public void saveModel(ServiceReference serviceReference) {
        // 1. Get ResourceSet and URI from service properties
        ResourceSet resourceSet = (ResourceSet) serviceReference.getProperty("resourceset");
        URI uri = (URI) serviceReference.getProperty("uri");

        // 2. Serialize model to bytes
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Resource resource = resourceSet.getResource(uri, true);
        resource.save(baos, xmlSaveOptions);

        // 3. Store in JUDO_MODEL_VERSIONS table
        ModelStoreRepository repository = new ModelStoreRepository(dataSource, tableName);
        repository.addVersion(ModelVersion.builder()
            .name(modelName)
            .type(extractTypeFromUri(uri))  // "esm", "psm", "asm"
            .version(version)
            .data(baos.toByteArray())
            .build());
    }
}
```

**What triggers it:** `LiquibaseModelDataSourcePrehook.prepare()` creates a factory configuration for this component (see Step 6, first deployment path). OSGi DS instantiates it when the DataSource reference is satisfied.

### JUDO_MODEL_VERSIONS Table Schema

```sql
CREATE TABLE JUDO_MODEL_VERSIONS (
    NAME        VARCHAR(255)  NOT NULL,   -- e.g., "Northwind"
    TYPE        VARCHAR(255)  NOT NULL,   -- "rdbms", "liquibase", "esm", "psm", "asm"
    VERSION     VARCHAR(255),             -- e.g., "1.0.0"
    DATA        BLOB,                     -- Serialized model XML bytes
    SIZE        BIGINT,                   -- Size of DATA in bytes
    CREATE_TIME TIMESTAMP,                -- When this row was inserted
    PRIMARY KEY (NAME, TYPE, VERSION)
);

CREATE INDEX JUDO_MODEL_VERSIONS_TIME_IDX ON JUDO_MODEL_VERSIONS (CREATE_TIME);
```

### Marker Service Chain

The readiness chain ensures components activate in the correct order:

```
SchemaIsReady  ──→  PersistenceReady  ──→  DAO Components  ──→  Dispatcher  ──→  REST API
  (schema OK)     (datasource wrapped)   (data access OK)    (logic ready)    (serving)
```

Each arrow represents an **OSGi service dependency** — the component on the right has a `@Reference` to the service on the left. OSGi DS will not activate a component until all its references are satisfied.

### ConfigurationAdmin Factory PIDs Summary

| Factory PID | Created By | When | What It Triggers |
|---|---|---|---|
| `hu.blackbelt.judo.services.hsqldb.server.HsqldbServer` | HSQLDB Tracker | LiquibaseModel detected | HSQLDB server + PAX-JDBC datasource |
| `org.ops4j.datasource` | PostgreSQL Tracker | Connection test passes | PAX-JDBC PostgreSQL datasource |
| `hu.blackbelt.judo.services.persistence.LiquibaseModelDataSourcePrehook` | Both dialect trackers | LiquibaseModel detected | PreHook component (Liquibase execution) |
| `hu.blackbelt.judo.services.persistence.hsqldb.component.HsqldbPersistenceIsReadyRegistratorComponent` | HSQLDB Init Tracker | DataSource available | PersistenceReady marker |
| `hu.blackbelt.judo.services.persistence.postgresql.component.PostgresqlPersistenceIsReadyRegistratorComponent` | PostgreSQL Init Tracker | DataSource available | PersistenceReady marker |
| `hu.blackbelt.judo.services.persistence.ModelStoreVersionSaveTracker` | Prehook (first deploy) | Schema created | ESM/PSM/ASM model persistence |

### Error Scenarios

| Scenario | What Happens | Recovery |
|---|---|---|
| **RDBMS model changed** (schema drift) | `checkModelIsIdentical()` throws `IllegalStateException` with RED colored output. Resilience4j retries up to 1000 times. | Deploy the correct model version, or set `ignoreVersionCheck=true` to force. |
| **PostgreSQL unreachable** | `PostgresqlConnectionTester.testConnection()` throws `ConnectException`. Resilience4j retries up to 1000 times with exponential backoff. | Start PostgreSQL. The retry loop will detect it and proceed. |
| **Liquibase changelog fails** | `LiquibaseException` is thrown from `LiquibaseVersionUpdate.executeModel()`. SchemaIsReady is never registered. | Fix the model that generates the invalid changelog. The entire chain stalls — no DataSource, no DAO, no REST API. |
| **Concurrent deployment (cluster)** | Node A performs migration and stores version. Node B's compatibility check fails initially (model not yet stored), retries until Node A finishes. | Automatic — the retry mechanism handles this. |

---

## Request Flow: HTTP to Database

### Complete Sequence

```
┌─────────────────────────────────────────────────────────────────────┐
│  1. HTTP REQUEST                                                    │
│     GET /api/northwind/Product/123                                  │
│     Authorization: Bearer <jwt-token>                               │
│     Content-Type: application/json                                  │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────────────┐
│  2. CXF PRE-MATCH FILTERS                                          │
│     SetDefaultContentTypePreMatchContainerRequestFilter             │
│     → Sets Content-Type if missing                                  │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────────────┐
│  3. CXF IN-INTERCEPTORS (sequential)                                │
│                                                                     │
│  a) ExchangeIdDecorator                                             │
│     → Generates unique exchange ID, attaches to request             │
│                                                                     │
│  b) KeycloakLoginInterceptor (if Keycloak enabled)                  │
│     → Extracts JWT from Authorization header                        │
│     → Validates token via OpenIdConfigurationProvider               │
│     → Maps client ID to actor type                                  │
│     → Stores auth info in SecurityContext                            │
│                                                                     │
│  c) JudoAuthorizingInterceptor                                      │
│     → Reads operation metadata from AsmModel                        │
│     → Evaluates access control rules                                │
│     → Throws AccessDeniedException if unauthorized                  │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────────────┐
│  4. JAX-RS RESOURCE METHOD (generated from model)                   │
│     → Invokes Dispatcher.call(operation, payload)                   │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────────────┐
│  5. DISPATCHER (DefaultDispatcher)                                  │
│                                                                     │
│  a) Initialize ThreadContext                                        │
│     → Store request metadata (user, principal, actor)               │
│                                                                     │
│  b) Validate Payload (PayloadValidator)                             │
│     → Check required fields, patterns, lengths                      │
│     → Throw ValidationException if invalid                          │
│                                                                     │
│  c) Resolve Actor (DefaultActorResolver)                            │
│     → Map authenticated principal → actor instance                  │
│     → Query DAO for actor data                                      │
│                                                                     │
│  d) Execute Operation                                               │
│     → Look up in DispatcherFunctionProvider                         │
│     → Call script function or SDK implementation                    │
│     → Function interacts with DAO for data access                   │
│                                                                     │
│  e) Collect Metrics (if enabled)                                    │
│     → Record execution time, operation counts                       │
│                                                                     │
│  f) Build Response Payload                                          │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────────────┐
│  6. DAO EXECUTION (during operation)                                │
│                                                                     │
│  UserManagedWrappedDao (composite)                                  │
│    → Wraps user/tenant context                                      │
│    → Delegates to RdbmsDAOImpl                                      │
│                                                                     │
│  RdbmsDAOImpl                                                       │
│    │                                                                │
│    ├── READ: QueryFactory → RdbmsBuilder → SQL                      │
│    │         SelectStatementExecutor.execute(sql, params)           │
│    │         InstanceCollector.collect(resultSet) → entities        │
│    │                                                                │
│    └── WRITE: ModifyStatementExecutor.execute(sql, params)          │
│               → INSERT / UPDATE / DELETE                            │
│                                                                     │
│  RdbmsBuilder                                                       │
│    ├── Uses RdbmsResolver to map ASM → RDBMS (table/column names)  │
│    ├── Uses Dialect for DB-specific SQL syntax                      │
│    └── Uses RdbmsParameterMapper for type conversion               │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────────────┐
│  7. RESPONSE                                                        │
│                                                                     │
│  PayloadMessageBodyWriter                                           │
│    → Serializes Payload to JSON via Jackson ObjectMapper            │
│                                                                     │
│  CXF OUT-INTERCEPTORS                                               │
│    → ExchangeIdResponseWriter adds X-Exchange-Id header            │
│                                                                     │
│  HTTP RESPONSE                                                      │
│    Status: 200 OK                                                   │
│    Headers: Content-Type: application/json, X-Exchange-Id: <uuid>  │
│    Body: {"data": {...}, "metrics": {...}}                          │
└─────────────────────────────────────────────────────────────────────┘
```

### Error Handling Path

```
Exception thrown at any point
       │
       ▼
FaultInterceptor (CXF fault chain)
  → Logs exception (if logException=true)
  → Wraps in fault info
       │
       ▼
ExceptionMapper (JAX-RS)
  ├── ClientExceptionMapper  → 4xx responses
  └── RuntimeExceptionMapper → 5xx responses
       │
       ▼
HTTP Error Response
  Status: 400/500
  Headers: X-Exchange-Id, X-Fault
  Body: {"fault": {...}, "cause": "..."}
```

### CXF Interceptor Chain Summary

| Direction | Interceptor | Purpose |
|---|---|---|
| IN | `ExchangeIdDecorator` | Assigns request ID |
| IN | `KeycloakLoginInterceptor` | OAuth2/OIDC authentication |
| IN | `JudoAuthorizingInterceptor` | Access control |
| OUT | `PayloadMessageBodyWriter` | JSON serialization |
| OUT | `ExchangeIdResponseWriter` | Propagates exchange ID |
| FAULT | `FaultInterceptor` | Exception handling |
| FAULT | `ExchangeIdResponseWriter` | Exchange ID on errors too |

---

## Appendix: Key Classes Reference

### Core OSGi Infrastructure

| Class | Package | Module | Purpose |
|---|---|---|---|
| `TrackerBasedComponentActivator` | `hu.blackbelt.judo.services.core.osgi` | `judo-services-core-osgi` | Master service tracker and component lifecycle manager |
| `TrackerBasedComponentConfigurator` | `hu.blackbelt.judo.services.core.osgi` | `judo-services-core-osgi` | Interface for defining component creation per source |

### Model Deployment

| Class | Package | Module | Purpose |
|---|---|---|---|
| `ModelDeployer` | `hu.blackbelt.judo.services.karaf.model.deployer` | `judo-services-karaf-model-deployer` | File-based (FileInstall) model deployment |
| `ModelBundleTracker` | `hu.blackbelt.judo.services.model.bundle.deployer` | `judo-services-model-bundle-deployer` | Bundle-based model discovery |
| `BundleModelHolder` | `hu.blackbelt.judo.services.model.bundle.deployer` | `judo-services-model-bundle-deployer` | Holds all models loaded from a bundle |
| `BundleModelRegistrations` | `hu.blackbelt.judo.services.model.bundle.deployer` | `judo-services-model-bundle-deployer` | Registers/unregisters model services |

### Dispatcher Layer

| Class | Package | Module | Purpose |
|---|---|---|---|
| `DispatcherServiceActivator` | `hu.blackbelt.judo.services.dispatcher.osgi` | `judo-services-dispatcher-osgi` | Creates ~28 dispatcher components per model |
| `DefaultDispatcherComponent` | `hu.blackbelt.judo.services.dispatcher.osgi.component` | `judo-services-dispatcher-osgi` | Wraps `DefaultDispatcher` as OSGi service |
| `DefaultDispatcherFunctionProvider` | `hu.blackbelt.judo.services.dispatcher.osgi` | `judo-services-dispatcher-osgi` | Tracks script/SDK function availability |
| `DefaultContextComponent` | `hu.blackbelt.judo.services.dispatcher.osgi.component` | `judo-services-dispatcher-osgi` | Thread-local request context |
| `DefaultActorResolverComponent` | `hu.blackbelt.judo.services.dispatcher.osgi.component` | `judo-services-dispatcher-osgi` | Maps principal → actor instance |
| `FunctionTracker` | `hu.blackbelt.judo.services.dispatcher.osgi` | `judo-services-dispatcher-osgi` | Monitors Function services per model |
| `ValidatorTracker` | `hu.blackbelt.judo.services.dispatcher.osgi` | `judo-services-dispatcher-osgi` | Monitors Validator services per model |

### DAO Layer

| Class | Package | Module | Purpose |
|---|---|---|---|
| `RdbmsDaoActivator` | `hu.blackbelt.judo.services.dao.rdbms.osgi` | `judo-services-dao-rdbms-osgi` | Creates 7 DAO components per DataSource |
| `RdbmsDaoComponent` | `hu.blackbelt.judo.services.dao.rdbms.osgi.component` | `judo-services-dao-rdbms-osgi` | Core DAO: `RdbmsDAOImpl` |
| `RdbmsInstanceCollectorComponent` | `hu.blackbelt.judo.services.dao.rdbms.osgi.component` | `judo-services-dao-rdbms-osgi` | DB rows → entity graphs |
| `RdbmsResolverComponent` | `hu.blackbelt.judo.services.dao.rdbms.osgi.component` | `judo-services-dao-rdbms-osgi` | ASM → RDBMS schema mapping |
| `QueryFactoryComponent` | `hu.blackbelt.judo.services.dao.rdbms.osgi.component` | `judo-services-dao-rdbms-osgi` | Builds typed queries |
| `SelectStatementExecutorComponent` | `hu.blackbelt.judo.services.dao.rdbms.osgi.component` | `judo-services-dao-rdbms-osgi` | Executes SELECT queries |
| `ModifyStatementExecutorComponent` | `hu.blackbelt.judo.services.dao.rdbms.osgi.component` | `judo-services-dao-rdbms-osgi` | Executes INSERT/UPDATE/DELETE |
| `RdbmsBuilderComponent` | `hu.blackbelt.judo.services.dao.rdbms.osgi.component` | `judo-services-dao-rdbms-osgi` | SQL generation from models |
| `RdbmsCompositeDaoActivator` | `hu.blackbelt.judo.services.dao.compose` | `judo-services-dao-compose` | Creates composite DAO wrapper |
| `UserManagerdWrapperDaoComponent` | `hu.blackbelt.judo.services.dao.compose.component` | `judo-services-dao-compose` | User/tenant context wrapping |

### Persistence & Schema

| Class | Package | Module | Purpose |
|---|---|---|---|
| `LiquibaseModelDataSourcePrehook` | `hu.blackbelt.judo.services.persistence` | `judo-services-persistence` | Core schema init when DataSource created |
| `LiquibaseModelTrackerWithPrehook` | `hu.blackbelt.judo.services.persistence` | `judo-services-persistence` | Abstract: creates prehook configurations |
| `LiquibaseVersionUpdate` | `hu.blackbelt.judo.services.persistence` | `judo-services-persistence` | Executes Liquibase changelogs |
| `ModelStoreVersionSaveTracker` | `hu.blackbelt.judo.services.persistence` | `judo-services-persistence` | Saves model versions to DB |
| `RetryUtil` | `hu.blackbelt.judo.services.persistence` | `judo-services-persistence` | Resilience4j retry configuration |
| `LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker` | `hu.blackbelt.judo.services.persistence.hsqldb` | `judo-services-persistence-hsqldb` | HSQLDB server + datasource setup |
| `ModelDataSourceHsqldbInitTracker` | `hu.blackbelt.judo.services.persistence.hsqldb` | `judo-services-persistence-hsqldb` | HSQLDB managed datasource creation |
| `LiquibaseModelToPostgresqlDatabaseServiceTracker` | `hu.blackbelt.judo.services.persistence.postgresql` | `judo-services-persistence-postgresql` | PostgreSQL connection + datasource setup |
| `ModelDataSourcePostgresqlInitTracker` | `hu.blackbelt.judo.services.persistence.postgresql` | `judo-services-persistence-postgresql` | PostgreSQL init functions + managed DS |
| `PostgresqlConnectionTester` | `hu.blackbelt.judo.services.persistence.postgresql` | `judo-services-persistence-postgresql` | Tests PG connection before schema ops |

### Security

| Class | Package | Module | Purpose |
|---|---|---|---|
| `CxfSecurityActivator` | `hu.blackbelt.judo.services.security.cxf.osgi` | `judo-services-security-cxf-osgi` | Creates auth interceptor + CORS |
| `KeycloakCxfSecurityActivator` | `hu.blackbelt.judo.services.security.keycloak.cxf.osgi` | `judo-services-security-keycloak-cxf-osgi` | Creates Keycloak login interceptor |
| `JudoAuthorizingInterceptorComponent` | `hu.blackbelt.judo.services.security.cxf.osgi.component` | `judo-services-security-cxf-osgi` | Access control enforcement |
| `KeycloakLoginInterceptorComponent` | `hu.blackbelt.judo.services.security.keycloak.cxf.osgi.component` | `judo-services-security-keycloak-cxf-osgi` | OAuth2/OIDC token validation |

### CXF / REST

| Class | Package | Module | Purpose |
|---|---|---|---|
| `CxfActivator` | `hu.blackbelt.judo.services.cxf.osgi` | `judo-services-cxf-osgi` | Creates all CXF components per model |

### Health Check

| Class | Package | Module | Purpose |
|---|---|---|---|
| `StatusTracker` | `hu.blackbelt.judo.services.healthcheck.jmx` | `judo-services-healthcheck-osgi` | Monitors JudoApplicationReady, updates JMX MBean |

---

### OSGi Property Conventions

| Property | Set By | Used For |
|---|---|---|
| `name` | Model services (AsmModel, etc.) | Identifying model instances |
| `judo.model.name` | TrackerBasedComponentActivator | Wiring all model-scoped services |
| `type` | DAO services | Distinguishing `rdbms` vs `composite` DAOs |
| `dao.datasource.name` | DataSource services | Wiring DAO to datasource |
| `managed.datasource.name` | Persistence layer | Identifying managed datasources |
| `managed.datasource.dialect` | Persistence layer | `hsqldb` or `postgresql` |
| `.__createdBy` | TrackerBasedComponentActivator | Tracking which activator created a config |
