# JUDO Services

[![Build Status](https://github.com/BlackBeltTechnology/judo-services/actions/workflows/build.yml/badge.svg?branch=develop)](https://github.com/BlackBeltTechnology/judo-services/actions/workflows/build.yml)

## Introduction

This module contains the OSGi-based services that form the runtime backbone of the JUDO Platform. It provides 31 service bundles that are deployed into Apache Karaf, enabling multi-model server operation with REST APIs, persistence, security, and job scheduling.

## Context

This project is a building block of the [judo-community](https://github.com/BlackBeltTechnology/judo-community) aggregator project. See its documentation for how this module fits into the broader ecosystem.

## Module Overview

```mermaid
graph TD
    subgraph "Runtime Core"
        CORE[core-osgi]
        DISPATCH[dispatcher-osgi]
        FUNC[simple-function-dispatcher]
        DATATYPE[datatypemanager-osgi]
        HEALTH[healthcheck-osgi]
        APPIDX[application-index]
    end

    subgraph "Data Access & Persistence"
        DAO_COMPOSE[dao-compose]
        DAO_RDBMS[dao-rdbms-osgi]
        PERSIST[persistence]
        HSQLDB[persistence-hsqldb]
        PG[persistence-postgresql]
        HSQLDB_SRV[hsqldb-server]
    end

    subgraph "Transaction Management"
        TX_API[transaction-api]
        TX_SPRING[transaction-spring]
        TX_TRANSX[transaction-transx]
    end

    subgraph "Security"
        SEC[security-osgi]
        SEC_CXF[security-cxf-osgi]
        KC[security-keycloak-osgi]
        KC_CXF[security-keycloak-cxf-osgi]
        ACCESS[accessmanager-osgi]
    end

    subgraph "Web / API"
        CXF[cxf-osgi]
        JACKSON[jackson-objectmapper]
        EXPORT[export-jxls-osgi]
    end

    subgraph "Deployment"
        MODEL_DEPLOY[karaf-model-deployer]
        BUNDLE_DEPLOY[model-bundle-deployer]
        PROXY[karaf-proxy-configurator]
        WATCH[karaf-bundle-watch-configurator]
    end

    subgraph "Jobs"
        JOB[job]
        JOB_OSGI[job-osgi]
    end

    CORE --> DAO_RDBMS
    DAO_RDBMS --> DAO_COMPOSE
    DAO_RDBMS --> PERSIST
    PERSIST --> HSQLDB
    PERSIST --> PG
    PERSIST --> TX_API
    TX_API --> TX_SPRING
    TX_API --> TX_TRANSX
    CORE --> SEC
    SEC --> SEC_CXF
    SEC --> KC
    KC --> KC_CXF
    CXF --> DISPATCH
    JOB --> JOB_OSGI
```

## Service Modules

### Core & Infrastructure

| Module | Purpose |
|--------|---------|
| `judo-services-core-osgi` | Foundation layer — core OSGi services and IdentifierProvider |
| `judo-services-dispatcher-osgi` | Request/operation dispatcher |
| `judo-services-simple-function-dispatcher` | Function execution dispatcher |
| `judo-services-datatypemanager-osgi` | Data type management and validation |
| `judo-services-healthcheck-osgi` | Health check monitoring endpoints |
| `judo-services-application-index` | Application registry and indexing |

### Data Access & Persistence

| Module | Purpose |
|--------|---------|
| `judo-services-dao-compose` | DAO composition pattern for complex queries |
| `judo-services-dao-rdbms-osgi` | RDBMS data access objects (InstanceCollector, DAO, RdbmsResolver) |
| `judo-services-persistence` | Schema initialization via Liquibase, PAX JDBC pool, Resilience4j retry |
| `judo-services-persistence-hsqldb` | HSQLDB database dialect support |
| `judo-services-persistence-postgresql` | PostgreSQL database dialect support |
| `judo-services-hsqldb-server` | Embedded HSQLDB server for development |

### Transaction Management

| Module | Purpose |
|--------|---------|
| `judo-services-transaction-api` | Transaction abstraction interface |
| `judo-services-transaction-spring` | Spring-based transaction implementation |
| `judo-services-transaction-transx` | PAX TranX-based transaction implementation |

### Security

| Module | Purpose |
|--------|---------|
| `judo-services-security-osgi` | Core security — RealmExtractor and IdentityManager |
| `judo-services-security-cxf-osgi` | CXF-integrated security filters |
| `judo-services-security-keycloak-osgi` | Keycloak OAuth2/OIDC integration |
| `judo-services-security-keycloak-cxf-osgi` | Keycloak + CXF combined security |
| `judo-services-accessmanager-osgi` | Access control management |

### Web Services & API

| Module | Purpose |
|--------|---------|
| `judo-services-cxf-osgi` | Apache CXF JAX-RS application lifecycle and configuration |
| `judo-services-jackson-objectmapper` | Jackson JSON serialization configuration |
| `judo-services-export-jxls-osgi` | JXLS-based Excel/report export |

### Deployment & Configuration

| Module | Purpose |
|--------|---------|
| `judo-services-karaf-model-deployer` | Deploys models into Karaf at runtime |
| `judo-services-model-bundle-deployer` | Deploys model bundles |
| `judo-services-karaf-proxy-configurator` | Karaf HTTP proxy configuration |
| `judo-services-karaf-bundle-watch-configurator` | Watches for bundle changes and triggers redeployment |

### Job Scheduling

| Module | Purpose |
|--------|---------|
| `judo-services-job` | Core job scheduling and execution |
| `judo-services-job-osgi` | OSGi wrapper for job services |

## Service Initialization Flow

```mermaid
sequenceDiagram
    participant Karaf as Apache Karaf
    participant Core as core-osgi
    participant Persist as persistence
    participant Schema as SchemaIsReady
    participant DAO as dao-rdbms-osgi
    participant CXF as cxf-osgi
    participant Deployer as model-deployer

    Karaf->>Core: Activate core services
    Core->>Persist: Initialize datasource (PAX JDBC)
    Persist->>Persist: Run Liquibase migrations
    Persist->>Schema: Signal SchemaIsReady
    Schema->>DAO: Activate DAO services
    DAO->>CXF: Register JAX-RS endpoints
    Karaf->>Deployer: Watch for model bundles
    Deployer->>Core: Deploy model → activate services
```

## Contributing

Everyone is welcome to contribute to JUDO! Please read the [CONTRIBUTING](CONTRIBUTING.adoc) guide for details.

## License

This project is licensed under the [Eclipse Public License - v 2.0](https://www.eclipse.org/legal/epl-2.0/).
