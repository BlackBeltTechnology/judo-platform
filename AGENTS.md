# JUDO Platform - Project Documentation

## Project Overview


**Repository:** BlackBeltTechnology/judo-platform
**License:** Apache License, Version 2.0
**Java Version:** 21
**Build System:** Maven with wrapper (`./mvnw`), CI-friendly versioning via `${revision}` and flatten-maven-plugin

1. **OSGi runtime platform** that runs model-driven REST APIs inside Apache Karaf 4.4.8
2. **Model transformation pipeline** that converts EMF/Ecore models (ESM → PSM → ASM) into deployable REST services using the Tatami framework
3. **Multi-dialect persistence layer** with HSQLDB (dev/test) and PostgreSQL (production) support, schema management via Liquibase
4. **Security integration** with Keycloak for OAuth2/OpenID Connect authentication, plus CXF-based security filters
5. **Sample Northwind application** demonstrating both ESM and PSM model approaches with generated REST APIs, SDKs, and reports

## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Directory Structure

```
judo-platform/
├── pom.xml                              # Root reactor POM (Java 21, version 2.0.1-SNAPSHOT)
├── judo-platform-services/              # 31 OSGi service bundles (core runtime)
├── judo-platform-config-templates/      # Default OSGi ConfigurationAdmin templates
├── judo-platform-console-branding/      # Karaf console branding
├── judo-platform-northwind-esm-*/       # Northwind sample app (Enterprise Service Model)
├── judo-platform-northwind-psm-*/       # Northwind sample app (Platform Service Model)
├── judo-platform-karaf-features/        # Karaf feature descriptors
├── judo-platform-sdk-karaf-features/    # SDK-specific Karaf features
├── judo-platform-karaf-offline/         # Karaf offline distribution
├── judo-platform-sdk-karaf-offline/     # SDK Karaf offline distribution
├── judo-platform-karaf-kar/             # Karaf KAR archive
├── judo-platform-itest/                 # Integration tests (Python + Postman/Newman)
├── run-offline.sh / Run-Offline.ps1     # Run Karaf offline
├── run-northwind.sh / Run-Northwind.ps1 # Run Northwind sample
├── run-deployer.sh                      # Model deployer script
├── run-bundledeployer.sh                # Bundle deployer script
├── run-postgres.sh                      # Run with PostgreSQL
├── override/                            # Configuration overrides
└── logback-test.xml                     # Test logging config (referenced by all modules)
```

## Core Modules

### Platform Services (`judo-platform-services/`)

The heart of the runtime — 31 OSGi bundles organized into layers:

| Module | Type | Purpose |
|--------|------|---------|
| `judo-services-core-osgi` | Core | Foundation services, IdentifierProvider |
| `judo-services-dispatcher-osgi` | Core | Request/operation dispatcher |
| `judo-services-simple-function-dispatcher` | Core | Function execution |
| `judo-services-datatypemanager-osgi` | Core | Data type validation |
| `judo-services-dao-compose` | Data | DAO composition for complex queries |
| `judo-services-dao-rdbms-osgi` | Data | RDBMS data access (InstanceCollector, RdbmsResolver) |
| `judo-services-persistence` | Data | Schema init via Liquibase, datasource pooling |
| `judo-services-persistence-hsqldb` | Data | HSQLDB dialect |
| `judo-services-persistence-postgresql` | Data | PostgreSQL dialect |
| `judo-services-transaction-api` | Data | Transaction abstraction |
| `judo-services-transaction-spring` | Data | Spring transaction impl |
| `judo-services-transaction-transx` | Data | PAX TranX transaction impl |
| `judo-services-security-osgi` | Security | RealmExtractor, IdentityManager |
| `judo-services-security-cxf-osgi` | Security | CXF security filters |
| `judo-services-security-keycloak-osgi` | Security | Keycloak integration |
| `judo-services-security-keycloak-cxf-osgi` | Security | Keycloak + CXF |
| `judo-services-accessmanager-osgi` | Security | Access control |
| `judo-services-cxf-osgi` | Web | Apache CXF JAX-RS lifecycle |
| `judo-services-jackson-objectmapper` | Web | JSON serialization config |
| `judo-services-export-jxls-osgi` | Web | Excel/report export |
| `judo-services-karaf-model-deployer` | Deploy | Runtime model deployment |
| `judo-services-model-bundle-deployer` | Deploy | Bundle-based deployment |
| `judo-services-healthcheck-osgi` | Ops | Health check endpoints |
| `judo-services-job` / `job-osgi` | Jobs | Scheduled job execution |
| `judo-services-hsqldb-server` | Dev | Embedded HSQLDB for development |

### Northwind Sample Applications

| Module | Layer | Purpose |
|--------|-------|---------|
| `judo-platform-northwind-esm-model` | ESM | Enterprise Service Model definition |
| `judo-platform-northwind-esm-rest` | ESM | Generated REST endpoints |
| `judo-platform-northwind-esm-sdk` | ESM | Generated client SDK |
| `judo-platform-northwind-esm-internal` | ESM | Internal implementation |
| `judo-platform-northwind-esm-app` | ESM | Application bundle |
| `judo-platform-northwind-esm-report` | ESM | Report generation |
| `judo-platform-northwind-psm-model` | PSM | Platform Service Model definition |
| `judo-platform-northwind-psm-rest` | PSM | Generated REST endpoints |
| `judo-platform-northwind-psm-sdk` | PSM | Generated client SDK |
| `judo-platform-northwind-psm-internal` | PSM | Internal implementation |

### Packaging & Deployment

| Module | Purpose |
|--------|---------|
| `judo-platform-karaf-features` | Karaf feature XML descriptors for all service bundles |
| `judo-platform-sdk-karaf-features` | SDK-specific feature descriptors |
| `judo-platform-karaf-offline` | Complete offline Karaf distribution |
| `judo-platform-sdk-karaf-offline` | SDK offline Karaf distribution |
| `judo-platform-config-templates` | Default configuration properties |
| `judo-platform-console-branding` | Karaf shell branding |

## Technology Stack

### Core Technologies
- **Java 21** — source and target
- **Apache Karaf 4.4.8** — OSGi container and runtime
- **Apache CXF 3.6.8** — JAX-RS REST framework
- **Eclipse EMF/Ecore** — metadata and model management
- **Tatami** — model transformation pipeline (ESM → PSM → ASM → runtime)
- **Liquibase** — database schema versioning and migration
- **Keycloak 17.0.1** — OAuth2/OIDC authentication
- **Jackson 2.19.2** — JSON serialization
- **Resilience4j 1.7.1** — circuit breakers and retry patterns
- **Spring 5.2.0** — transaction management (via Spring JDBC)

### Build & Quality
- **Maven** with wrapper (`./mvnw`) — CI-friendly `${revision}` versioning
- **JUnit 5** (5.7.2) — unit testing
- **Pax Exam 4.13.5** — OSGi container testing
- **Newman/Postman** — API contract integration testing
- **JaCoCo 0.8.12** — code coverage
- **SonarQube** — static analysis (sonar.judo.technology)
- **Lombok 1.18.34** — boilerplate reduction
- **Maven Bundle Plugin 6.0.0** — OSGi bundle generation

## Build Commands

```bash
# Full build
./mvnw clean install

# Fast build (skip Karaf feature validation)
./mvnw clean install -P\!verify-feature
# or
./mvnw clean install -DskipFeaturesValidation

# Skip all module compilation
./mvnw -DskipModules=true

# Run a single test
./mvnw -Dtest=ClassName#methodName test

# Run integration tests
cd judo-platform-itest && python3 postman-integration-test.py

# Run Northwind integration tests
cd judo-platform-itest && python3 postman-integration-test.py -n

# Run Karaf offline
./run-offline.sh

# Run Northwind sample
./run-northwind.sh

# Run with PostgreSQL
./run-postgres.sh
```

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` (default) | All production modules |
| `itest` | Integration test module (`judo-platform-itest`) |
| `karafFeaturesModules` | Karaf feature descriptors only |
| `sign-artifacts` | GPG-sign artifacts for release |
| `release-dummy` | Deploy to local filesystem |
| `release-judong` | Deploy to Judong Nexus (nexus.judo.technology) |
| `release-central` | Deploy to Maven Central via Sonatype |
| `generate-github-asciidoc-diagrams` | Generate architecture diagrams |
| `update-source-code-license` | Update EPL-2.0 headers in source |

## Key Configuration Files

| File | Purpose |
|------|---------|
| `pom.xml` | Root reactor POM with all dependency versions and profiles |
| `logback-test.xml` | Shared test logging configuration (referenced by all modules via `${maven.multiModuleProjectDirectory}`) |
| `.mvn/jvm.config` | JVM args: heap 1-2GB, UTF-8, Java module opens for reflection |
| `.mvn/extensions.xml` | Maven extensions (Wagon file, Wagon WebDAV) |
| `judo-platform-config-templates/` | Default OSGi configuration templates |
| `override/` | Configuration overrides for local development |
| `.github/workflows/build.yml` | Main CI/CD workflow |
| `.github/CIFLOW.md` | Branching strategy and CI flow documentation |

## Development Environment

**Required:**
- Java 21 JDK
- Maven 3.6.0+ (or use bundled `./mvnw`)
- For integration tests: Python 3.9+, Newman 5.1.2+, Docker (for Keycloak)

**Supported Databases:**
- HSQLDB 2.5.1 (embedded, for development and testing)
- PostgreSQL 14 (production)

## Git Workflow

- **Main Branch:** `develop`
- **Versioning:** 2.0.1-SNAPSHOT (CI-friendly via `${revision}`)
- **Branching:** GitFlow — `develop`, `feature/JNG-XXX_summary`, `release/X.Y.Z`, `bugfix/JNG-XXX_summary`, `master`
- **Commit rule:** Every commit and PR must include a JIRA ticket number (`JNG-XXX`)
- **CI:** GitHub Actions — build on push to develop, PR validation, automatic Nexus deployment, SonarQube analysis

## Important Notes

1. **OSGi Declarative Services** — all service modules use `@Component` and `@Reference` annotations. The `TrackerBasedComponentActivator` pattern handles dynamic service loading.
2. **Model deployment is hot** — models can be deployed at runtime without restarting Karaf, via the model-deployer and bundle-watch services.
3. **CXF logging must be enabled before model deployment** — the logging feature must be installed first; already-running apps won't pick up config changes.
4. **Dual database support** — the `dialectList` property (`hsqldb,postgresql`) controls which SQL dialects are generated. Both are always built.
5. **Integration tests are Python-driven** — the itest module uses a Python script that orchestrates Maven builds, Karaf startup, model deployment, and Newman test execution.
6. **Karaf feature validation can be slow** — use `-P!verify-feature` or `-DskipFeaturesValidation` for faster development builds.
7. **JVM module opens required** — Java 21 requires `--add-opens` for `java.lang`, `java.util`, `java.time`, and `java.net` (configured in `.mvn/jvm.config` and surefire plugin).

## Related Documentation

- [README.md](README.md) — Project overview, build instructions, architecture diagrams
- [.github/CIFLOW.md](.github/CIFLOW.md) — GitFlow branching and CI/CD workflow details
- [judo-platform-itest/README.md](judo-platform-itest/README.md) — Integration test runner guide
- [judo-platform-services/README.md](judo-platform-services/README.md) — Services module overview
