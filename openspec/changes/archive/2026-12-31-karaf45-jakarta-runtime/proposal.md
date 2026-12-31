## Why

This change is part of the multi-module feature: **karaf45-jakarta-runtime**

### Master Feature Context
> Batch position 3 of 4. `karaf45-jakarta-spike` has the verdict `GO`; the scope comes from its findings.

## Why

Karaf 4.4 does not run on JDK 25, so the Karaf runtime of JUDO is limited to Java 21. Karaf 4.5 supports both. It runs on Java 21, which lets JUDO move the container first and the JDK later.

Karaf 4.5 uses Jakarta EE. Inside one container a bundle that uses `javax.ws.rs` or `javax.servlet` cannot work with services of the `jakarta` packages. Libraries, runtime, generators and application code therefore have to move together.

## What Changes

- **BREAKING**: Karaf 4.4.7 and 4.4.8 become 4.5.1, still on Java 21.
- **BREAKING**: REST, servlet and JAXB move from `javax.*` to `jakarta.*` in runtime, generators and templates. All other `javax` packages stay, because Karaf 4.5 and the libraries still work with them.
- CXF moves to 4.2.5, Jetty to 12, Jackson to 2.23.1. CXF 4 has no Karaf support any more, so JUDO maintains its own feature file and five classes.
- **BREAKING**: a new major version. Karaf 4.4 and the `javax` line get no more fixes after the switch.
- A migration guide for custom operations, interceptors and hand-written REST code.

## Capabilities

### New Capabilities
- `jakarta-karaf-runtime`: running JUDO applications on Karaf 4.5 with Jakarta APIs.

### Modified Capabilities
None at master level.

## Impact

- **19 modules** need real changes. Most work: `judo-platform`, `judo-runtime-core`, `cxf-jaxrs-application-manager`.
- **20 modules** only need the conversion script, for their integration tests.
- **Applications**: regenerate, and convert custom code that uses `javax` APIs.
- `judo-documentation` gets the migration guide; two of its pages show `javax.ws.rs` code.
- **`standalone-guice-runtime`** uses the same `judo-runtime-core` and moves to Jakarta too. Its application jars are rebuilt, or converted with Eclipse Transformer. Decided on 2026-12-30.
- **Out of scope**: JDK 25, removing Karaf, Spring Boot 4, the lightweight Karaf services (`karaf-web`, `karaf-light`).


### Module-Specific Context (judo-platform)
# judo-platform — module agent doctrine

## Module purpose

`judo-platform` is the runnable end of the estate: it is the Apache Karaf 4.5.1
distribution in which a generated JUDO application actually serves traffic. The
reactor assembles three things that only make sense together — (1) the OSGi
service layer (`judo-platform-services`, 30 bundles) that turns a deployed
ASM/RDBMS model into live behaviour: request dispatch, DAO over RDBMS,
datasource + Liquibase schema init per dialect, transaction demarcation,
CXF JAX-RS publishing, Keycloak-backed identity and access decisions, health
checks, jobs and hot model deployment; (2) the Karaf packaging around it —
feature descriptors, ConfigurationAdmin templates, console branding and two
self-contained offline distributions (plain and SDK); and (3) the Northwind
reference application, built twice (from an ESM source model and from a PSM
source model) through the Tatami workflow, which is simultaneously the demo,
the SDK example and the fixture the Postman/Newman integration suite drives.

Nothing downstream depends on this repo as a library. It is the terminal
consumer: judo-meta-*, judo-tatami-*, judo-dao-rdbms, judo-dispatcher and the
generators all converge here, so a breakage first becomes visible as a Karaf
bundle that will not resolve or an itest that will not go green.

**Repository:** BlackBeltTechnology/judo-platform ·
**Artifact:** `hu.blackbelt.judo:judo-platform` (packaging `pom`, version
`${revision}` = `3.0.0-SNAPSHOT`) · **License:** Apache-2.0 · **Java:** 21 ·
**Build:** Maven wrapper (`./mvnw`), CI-friendly `${revision}` +
flatten-maven-plugin.

## Reactor map

The root `pom.xml` declares its `<modules>` inside the `modules` profile, which
is active unless `-DskipModules=true` is passed. Two further profiles contribute
modules and are **not** active by default: `itest` and `karafFeaturesModules`.

<modules>
  <module>judo-platform-services</module>
  <module>judo-platform-config-templates</module>
  <module>judo-platform-console-branding</module>
  <module>judo-platform-northwind-psm-model</module>
  <module>judo-platform-northwind-psm-rest</module>
  <module>judo-platform-northwind-psm-sdk</module>
  <module>judo-platform-northwind-psm-internal</module>
  <module>judo-platform-northwind-esm-model</module>
  <module>judo-platform-northwind-esm-rest</module>
  <module>judo-platform-northwind-esm-sdk</module>
  <module>judo-platform-northwind-esm-internal</module>
  <module>judo-platform-northwind-esm-app</module>
  <module>judo-platform-northwind-esm-report</module>
  <module>judo-platform-standalone</module>
  <module>judo-platform-karaf-features</module>
  <module>judo-platform-sdk-karaf-features</module>
  <module>judo-platform-karaf-offline</module>
  <module>judo-platform-sdk-karaf-offline</module>
</modules>

| Module | Packaging | What it contributes |
|---|---|---|
| `judo-platform-services` | `pom` | Aggregator over the 30 runtime bundles — core/dispatcher/datatype manager, DAO (`dao-compose`, `dao-rdbms-osgi`), persistence (`persistence`, `-hsqldb`, `-postgresql`) and transactions (`transaction-api`, `-transx`, `-spring`), security (`security-osgi`, `-cxf-osgi`, `-keycloak-osgi`, `-keycloak-cxf-osgi`, `accessmanager-osgi`), web (`cxf-osgi`, `jackson-objectmapper`, `export-jxls-osgi`), deployment (`karaf-model-deployer`, `model-bundle-deployer`, `karaf-proxy-configurator`, `karaf-bundle-watch-configurator`), ops (`healthcheck-osgi`, `application-index`, `job`, `job-osgi`, `hsqldb-server`, `simple-function-dispatcher`) and `judo-services-tests-aggregator` for coverage. This is the code that makes a deployed model executable. |
| `judo-platform-config-templates` | `bundle` | Ships the default OSGi ConfigurationAdmin `.cfg` templates the distributions boot with — datasource, dispatcher, security and CXF settings — so a fresh Karaf starts configured rather than blank. |
| `judo-platform-console-branding` | `bundle` | Overrides the Karaf shell banner/branding so an operator can see at a glance that the container is a JUDO platform instance. |
| `judo-platform-northwind-psm-model` | `bundle` | Runs the Tatami workflow from the Northwind **PSM** source model down to the deployable ASM/RDBMS/measure/expression artifacts, and packages them as a model bundle the deployer can install. |
| `judo-platform-northwind-psm-rest` | `bundle` | JAX-RS API types generated from the PSM model by `judo-psm-generator-maven-plugin`. Development-time dependency for IDE use; not part of the runtime distribution. |
| `judo-platform-northwind-psm-sdk` | `bundle` | Generated PSM SDK API — the typed client surface a developer codes against. Development dependency, not deployed. |
| `judo-platform-northwind-psm-internal` | `bundle` | Generated internal SDK wrapper backing the PSM SDK API. Development dependency, not deployed. |
| `judo-platform-northwind-esm-model` | `bundle` | Same Northwind domain expressed as an **ESM** source model, transformed by the Tatami workflow (ESM → PSM → ASM/RDBMS) and packaged as a deployable model bundle. The ESM path is the one the itest suite exercises. |
| `judo-platform-northwind-esm-rest` | `bundle` | Generated JAX-RS API types for the ESM variant. Development dependency, not deployed. |
| `judo-platform-northwind-esm-sdk` | `bundle` | Generated ESM SDK API surface. Development dependency, not deployed. |
| `judo-platform-northwind-esm-internal` | `bundle` | Generated internal SDK wrapper backing the ESM SDK API. Development dependency, not deployed. |
| `judo-platform-northwind-esm-app` | `bundle` | Hand-written application bundle on top of the ESM SDK — the worked example of custom business logic riding a generated model. |
| `judo-platform-northwind-esm-report` | `bundle` | JasperReports definitions and their compiled artifacts (`jasperreports-plugin`) for the ESM sample, demonstrating report export through `judo-services-export-jxls-osgi`. |
| `judo-platform-standalone` | `jar` | Runs an application in a plain Java process on the Guice runtime, from jars that also run on Karaf, with the `JUDO_PLATFORM_*` settings of Karaf. Not an OSGi bundle and not part of the Karaf distributions. Attaches `distribution` `tar.gz`: `lib/`, start script, Dockerfile. Applications take libraries from there: `dependencyManagement` of this module does not work in another one. |
| `judo-platform-karaf-features` | `feature` | The Karaf feature XML that names every platform bundle and its third-party prerequisites — the contract the offline assemblies resolve against. Validated by `verify-feature` unless skipped. Core features Epsilon-free; new `judo-zeta` feature (`${judo-zeta-version}`) carries Zeta bundles; optional `judo-platform-etl` for `judo.transformation.mode=ETL`; `karaf:verify` 46 features pass (`src/main/feature/AGENTS.md`). |
| `judo-platform-sdk-karaf-features` | `feature` | Feature XML for the SDK flavour: the subset plus SDK-only bundles used when the container hosts a developer SDK build. |
| `judo-platform-karaf-offline` | `karaf-assembly` | Assembles a complete, network-free Karaf distribution with all features pre-provisioned — the artifact `run-offline.sh` starts. |
| `judo-platform-sdk-karaf-offline` | `karaf-assembly` | The SDK counterpart offline Karaf assembly, built from the SDK feature set. |
| `judo-platform-itest` (profile `itest`) | `jar` | Python-driven integration harness: builds a model, boots Karaf, deploys, then runs Postman collections through Newman. Also Pax Exam Karaf tests of the persisted query model (`src/test`, run by surefire under `-P itest`; the Postman profiles skip them). See change: persisted-query-model. `standalone-integration-test.py` runs Northwind collection on standalone distribution, without Karaf. |

`judo-platform-karaf-kar/` exists on disk but is **not** listed in any
`<modules>` block — it does not build as part of this reactor.

## Build commands

Use the bundled Maven wrapper (`./mvnw`), never a repo-root `mvn`.

```bash
# Full build
./mvnw clean install

# Fast build (skip Karaf feature validation)
./mvnw clean install -P\!verify-feature
# or
./mvnw clean install -DskipFeaturesValidation

# Skip all module compilation (parent POM only)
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

Further runner scripts live at the repo root: `run-northwind-postgres.sh`,
`run-deployer.sh`, `run-bundledeployer.sh`, and the PowerShell equivalents
`Run-Offline.ps1`, `Run-Northwind.ps1`, `Run-BundleDeployer.ps1`.

### Maven profiles

| Profile | Purpose |
|---------|---------|
| `modules` | All production modules. Active unless `-DskipModules=true`. |
| `itest` | Adds the integration test module (`judo-platform-itest`); it is also in `modules` since persisted-query-model. |
| `karafFeaturesModules` | Builds only the two feature descriptor modules. Opt-in. |
| `sign-artifacts` | GPG-sign artifacts for release |
| `release-dummy` | Deploy to local filesystem |
| `release-judong` | Deploy to Judong Nexus (nexus.judo.technology) |
| `release-central` | Deploy to Maven Central via Sonatype |
| `generate-github-asciidoc-diagrams` | Generate architecture diagrams |
| `update-source-code-license` | Update EPL-2.0 headers in source |

### Build-affecting configuration

- The root `pom.xml` is the single place dependency versions and all profiles
  above are declared.
- `logback-test.xml` at the repo root is the shared test logging config; every
  module references it via `${maven.multiModuleProjectDirectory}`, so moving or
  renaming it breaks every surefire run.
- `.mvn/jvm.config` sets heap 1–2 GB, UTF-8, and the Java module `--add-opens`
  needed for reflection; `.mvn/extensions.xml` registers the Wagon file and
  Wagon WebDAV extensions used by the release profiles.
- `judo-platform-config-templates/` supplies default OSGi configuration;
  `override/` holds local-development configuration overrides.
- CI lives in `.github/workflows/build.yml`; the branching/CI contract is
  documented in `.github/CIFLOW.md`.

## Technology stack

**Core:** Java 21 · Apache Karaf 4.5.1 (OSGi container) · Apache CXF 4.2.5
(JAX-RS) · Eclipse EMF/Ecore · Tatami (ESM → PSM → ASM → runtime) ·
Liquibase (schema versioning) · Keycloak 17.0.1 (OAuth2/OIDC) ·
Jackson 2.23.1 · Resilience4j 1.7.1 · Spring 5.3 (Spring JDBC transactions).

**Build & quality:** Maven wrapper with `${revision}` versioning · JUnit 5.7.2 ·
Pax Exam 4.13.5 (OSGi container tests) · Newman/Postman (API contract itests) ·
JaCoCo 0.8.16 · SonarQube (sonar.judo.technology) · Lombok 1.18.48 ·
Maven Bundle Plugin 6.0.0.

## Development environment

**Required:** Java 21 JDK; Maven 3.6.0+ (or the bundled `./mvnw`); for
integration tests Python 3.9+, Newman 5.1.2+, and Docker (for Keycloak).

**Supported databases:** HSQLDB 2.5.1 (embedded, development and testing) and
PostgreSQL 14 (production).

## Git workflow

- **Main branch:** `develop`
- **Versioning:** 3.0.0-SNAPSHOT, CI-friendly via `${revision}`
- **Branching:** GitFlow — `develop`, `feature/JNG-XXX_summary`,
  `release/X.Y.Z`, `bugfix/JNG-XXX_summary`, `master`
- **Commit rule:** every commit and PR must include a JIRA ticket (`JNG-XXX`)
- **CI:** GitHub Actions — build on push to develop, PR validation, automatic
  Nexus deployment, SonarQube analysis

## Important notes

1. **OSGi Declarative Services** — all service modules use `@Component` and
   `@Reference`. The `TrackerBasedComponentActivator` pattern handles dynamic
   service loading.
2. **Model deployment is hot** — models can be deployed at runtime without
   restarting Karaf, via the model-deployer and bundle-watch services.
3. **CXF logging must be enabled before model deployment** — the logging feature
   must be installed first; already-running apps won't pick up config changes.
4. **Dual database support** — the `dialectList` property
   (`hsqldb,postgresql`) controls which SQL dialects are generated. Both are
   always built.
5. **Integration tests are Python-driven** — the itest module uses a Python
   script that orchestrates Maven builds, Karaf startup, model deployment and
   Newman test execution.
6. **Karaf feature validation can be slow** — use `-P!verify-feature` or
   `-DskipFeaturesValidation` for faster development builds.
7. **JVM module opens required** — Java 21 requires `--add-opens` for
   `java.lang`, `java.util`, `java.time` and `java.net` (configured in
   `.mvn/jvm.config` and the surefire plugin).

## Code instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Related documentation

- [README.md](README.md) — Project overview, build instructions, architecture diagrams
- [.github/CIFLOW.md](.github/CIFLOW.md) — GitFlow branching and CI/CD workflow details
- [judo-platform-itest/README.md](judo-platform-itest/README.md) — Integration test runner guide
- [judo-platform-services/README.md](judo-platform-services/README.md) — Services module overview

<!-- dox-doctrine -->
## Documentation Update Protocol (WRITE discipline)

Per-directory `AGENTS.md` files form a tree. Each directory `AGENTS.md` is the
per-file record for the files in that directory. This module-root `AGENTS.md`
holds doctrine + architecture pointers only — never a per-file index.

**Keep the root lean.** This file loads into every agent turn — every byte costs
tokens on every turn. A verbose root file buries the rules the model must follow
(signal dilution) and measurably degrades adherence; a lean file keeps doctrine
salient. Default assumption: your update does NOT belong in the root — route it
by the table below.

**Route every doc update by kind:**

| Kind of update | Goes in |
|---|---|
| New file in a directory, or its per-file detail / change history | Nearest directory `AGENTS.md`. Add a `` | `<basename>` | <purpose> | `` row, path-alphabetical. |
| Data flow, protocol, architecture rationale | `docs/architecture.md` or a `docs/<topic>.md` |
| End-user / developer setup | `README.md` |
| Cross-cutting rule every agent needs every turn (rare) | this module-root `AGENTS.md` |

**Read before editing (chain walk).** Before editing a file, read the nearest
`AGENTS.md` chain root→leaf so you know the file's recorded purpose, contracts,
and change history. Do not edit blind.

**Update after editing (closeout pass).** After changing a file, update its row
in the nearest directory `AGENTS.md`: find the file's row, update its purpose in
place; if absent, add it in path-alphabetical order. New directory → scaffold
its `AGENTS.md`. One row per file. The purpose carries a one-line summary, key
exported symbols, contracts/invariants, and `See change: <id>` history.

**Row style (caveman).** Short declarative fragments. Drop articles. Subject →
verb → object, present tense. One fact per row. Prefer concrete tokens (paths,
symbols, env vars) over prose. Keep identifiers verbatim.

**Size rule — split an over-large directory `AGENTS.md` file-based.** pi
auto-injects a directory `AGENTS.md` on every turn when cwd sits at/below it, so
an over-large directory `AGENTS.md` is not supported. Split it file-based: a row
exceeding the length threshold promotes to a per-file `<File>.AGENTS.md`
sidecar carrying that file's full detail (including every `See change:`). The
sidecar is pull-only — its name is not `AGENTS.md`, so pi never auto-injects it
— yet it stays search-indexed (`agents` doc_type). The directory `AGENTS.md`
keeps a one-line summary plus a `→ see `<File>.AGENTS.md`` pointer. Rows within
the threshold stay verbatim (lossless).

## Finding docs (READ discipline)

`kb_*` tools are faster and cheaper than raw search — they return a one-line
purpose + key exports per file, not raw bytes. **This fires on the ACTION, not
the intent** — before you `grep`/`rg` for a symbol, `cat`/read a file to learn
what it does, or chase an import, the kb call goes first. It fires **even
mid-task when you already know the file**; knowing the file does not exempt you.
When your reflex is the left column, run the right column instead:

| You're about to… | Do this FIRST instead |
|---|---|
| `grep -rn "SymbolName" src/` — find where a fn / type / const lives | `kb_search --doc-type agents "SymbolName"` — tree indexes key exports per file |
| `grep -rn "feature\|topic" src/` — how does X work / where's X handled | `kb_search "feature topic"` |
| `cat` / read a file just to learn its purpose before editing | `kb agents <path>` — one-line purpose + exports + change history |
| chase imports / callers across files | `kb_neighbors <path\|heading>` |
| read one doc section in full | `kb_get <path> <section>` |

**Fall-through (explicit):** if the kb call returns nothing relevant, `rg` /
source read is allowed — then add the missing directory `AGENTS.md` row per the
WRITE discipline. kb does NOT replace grep; it goes first.


## What Changes

Changes specific to `judo-platform` as part of the karaf45-jakarta-runtime feature.
See design.md and tasks.md for implementation details.
