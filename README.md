# JUDO Platform

JUDO Platform is an OSGi-based modular runtime built on Apache Karaf that provides a model-driven architecture for generating and running REST APIs. It transforms EMF/Ecore models (ESM and PSM) into fully functional REST services with persistence to HSQLDB or PostgreSQL.

## Enable Request/Response Message Logging

JAX-RS requests are handled by [Apache CXF](https://cwiki.apache.org/confluence/display/CXF20DOC/Message+Logging), which provides a logging extension for capturing request and response messages.

To enable logging on a Karaf instance started by the `run-offline` script:

```bash
feature:install cxf-features-logging
config:property-set -p org.apache.cxf.features.logging enabled true
```

> **Important:** Logging must be enabled **before** deploying models. An already-running application is not triggered by configuration changes after deployment.

## Query model: persisted artifact and `queryModelMode`

A model bundle built after `persisted-query-model` carries `model/<name>-query.model`, the persisted logical query model of
the model (written by the model build, last, stamped with the SHA-256 of the ASM, measure and expression model files, the
generator of `judo-tatami-asm2query` and the model name). `BundleModelHolder` only *locates* it; the `QueryFactory` of a model
is obtained by `QueryModelLoadOrBuild` in `QueryFactoryComponent`, which restores it when every stamp matches, otherwise builds
the query model from the expression model of the bundle, as before. Bundles without the file build at boot.

`queryModelMode` (configuration of `RdbmsDaoActivator` and `SingleDatasourceRdbmsDaoActivator`, template variable
`queryModelMode`, environment `JUDO_PLATFORM_QUERY_MODEL_MODE`, default `auto`) is propagated to every `QueryFactoryComponent`
the activator creates:

| Mode | Behaviour |
|------|-----------|
| `auto` | restore a usable artifact, otherwise build (INFO when the file is absent, WARN when it is corrupt or stale) |
| `load` | restore it, fail the activation of the component (no `QueryFactory` of that model) when it cannot be used |
| `build` | always build, the artifact is never opened |

The mode is a property of the activator configuration: different models get different modes through different activators
(e.g. `RdbmsDaoActivator` for the datasource model, `SingleDatasourceRdbmsDaoActivator` with `targetDatasourceModelName` for
the others). Rollback: `queryModelMode=build`, or leave the file out of the model bundle.

## Building

### Full Build

```bash
./mvnw clean install
```

### Faster Build (Skip Karaf Feature Validation)

Apache Karaf feature validation can be slow. Disable it with either approach:

```bash
./mvnw clean install -P\!verify-feature
```

or:

```bash
./mvnw clean install -DskipFeaturesValidation
```

### Skip All Modules

```bash
./mvnw -DskipModules=true
```

### Run a Single Test

```bash
./mvnw -Dtest=ClassName#testMethodName test
```

## Architecture Overview

The platform is organized as a Maven multi-module project targeting Java 21. The runtime is deployed into Apache Karaf 4.4.8 as OSGi bundles.

```mermaid
graph TD
    subgraph "Core Services"
        SERVICES[judo-platform-services<br/>31 OSGi service modules]
    end

    subgraph "Sample Applications"
        ESM_MODEL[northwind-esm-model] --> ESM_REST[northwind-esm-rest]
        ESM_REST --> ESM_SDK[northwind-esm-sdk]
        ESM_REST --> ESM_APP[northwind-esm-app]
        ESM_MODEL --> ESM_INTERNAL[northwind-esm-internal]
        PSM_MODEL[northwind-psm-model] --> PSM_REST[northwind-psm-rest]
        PSM_REST --> PSM_SDK[northwind-psm-sdk]
        PSM_MODEL --> PSM_INTERNAL[northwind-psm-internal]
    end

    subgraph "Packaging & Deployment"
        FEATURES[karaf-features] --> OFFLINE[karaf-offline]
        SDK_FEATURES[sdk-karaf-features] --> SDK_OFFLINE[sdk-karaf-offline]
    end

    subgraph "Configuration"
        CONFIG[config-templates]
        BRANDING[console-branding]
    end

    ESM_REST --> SERVICES
    PSM_REST --> SERVICES
    FEATURES --> SERVICES
```

### Service Module Categories

```mermaid
graph LR
    subgraph "Data Access"
        DAO_COMPOSE[dao-compose]
        DAO_RDBMS[dao-rdbms-osgi]
        PERSIST[persistence]
        HSQLDB[persistence-hsqldb]
        PG[persistence-postgresql]
    end

    subgraph "Security"
        SEC[security-osgi]
        SEC_CXF[security-cxf-osgi]
        KC[security-keycloak-osgi]
        KC_CXF[security-keycloak-cxf-osgi]
    end

    subgraph "Web / API"
        CXF[cxf-osgi]
        JACKSON[jackson-objectmapper]
    end

    subgraph "Transactions"
        TX_API[transaction-api]
        TX_SPRING[transaction-spring]
        TX_TRANSX[transaction-transx]
    end

    subgraph "Runtime Core"
        CORE[core-osgi]
        DISPATCH[dispatcher-osgi]
        DATATYPE[datatypemanager-osgi]
    end

    CORE --> DAO_RDBMS
    DAO_RDBMS --> PERSIST
    PERSIST --> HSQLDB
    PERSIST --> PG
    SEC --> SEC_CXF
    SEC --> KC
    KC --> KC_CXF
    TX_API --> TX_SPRING
    TX_API --> TX_TRANSX
```

### Request Processing Flow

```mermaid
sequenceDiagram
    participant Client
    participant CXF as CXF JAX-RS
    participant Security as Security Filter
    participant Dispatcher as Dispatcher
    participant DAO as DAO Layer
    participant DB as Database

    Client->>CXF: HTTP Request
    CXF->>Security: Authenticate
    Security->>CXF: Identity
    CXF->>Dispatcher: Dispatch operation
    Dispatcher->>DAO: Execute query/command
    DAO->>DB: SQL (HSQLDB/PostgreSQL)
    DB-->>DAO: Result set
    DAO-->>Dispatcher: Entities
    Dispatcher-->>CXF: Response payload
    CXF-->>Client: HTTP Response (JSON)
```

## Key Dependencies

```mermaid
graph LR
    subgraph "External Frameworks"
        KARAF[Apache Karaf 4.4.8]
        CXF_EXT[Apache CXF 3.6.8]
        EMF[Eclipse EMF]
        KEYCLOAK[Keycloak 17.0.1]
        LIQUIBASE[Liquibase]
    end

    subgraph "JUDO Ecosystem"
        TATAMI[Tatami<br/>Model Transformations]
        RUNTIME_CORE[Runtime Core]
        META[Meta Models<br/>ESM / PSM / ASM]
    end

    subgraph "JUDO Platform"
        PLATFORM[judo-platform]
    end

    PLATFORM --> KARAF
    PLATFORM --> CXF_EXT
    PLATFORM --> EMF
    PLATFORM --> KEYCLOAK
    PLATFORM --> LIQUIBASE
    PLATFORM --> TATAMI
    PLATFORM --> RUNTIME_CORE
    PLATFORM --> META
```

## Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` (default) | Includes all production modules |
| `itest` | Includes the `judo-platform-itest` integration test module (it is also part of `modules`: its Karaf tests run in the default build) |
| `karafFeaturesModules` | Builds only Karaf feature descriptors |
| `sign-artifacts` | GPG-signs artifacts for release |
| `release-dummy` | Deploys to local filesystem (for testing) |
| `release-judong` | Deploys to Judong Nexus repository |
| `release-central` | Deploys to Maven Central via Sonatype |
| `generate-github-asciidoc-diagrams` | Generates architecture diagrams from AsciiDoc |
| `update-source-code-license` | Updates EPL-2.0 license headers in source files |
