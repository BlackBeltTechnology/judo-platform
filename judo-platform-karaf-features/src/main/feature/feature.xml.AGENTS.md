# `feature.xml`

Platform Karaf feature descriptor (`judo-platform-${project.version}`). Validated by `verify-feature` (list in `../../../pom.xml`).

## Query transformation feature (persisted-query-model)

- NEW `judo-tatami-asm2query` (version `${judo-tatami-version}`, bundle `${judo-tatami-base-version}`, modelled on `judo-tatami-asm2expression`): features `judo-meta-asm`, `-expression`, `-expression-asm`, `-measure`, `-jql`, `-query`, `judo-tatami-core`, plus `judo-tatami-asm2expression` and `apache-commons-lang3` (the bundle imports `hu.blackbelt.judo.tatami.asm2expression`, `org.apache.commons.lang3`).
- `judo-services-expression` drops the `judo-runtime-core-expression` bundle (module removed) and depends on it; `judo-services-persistence` drops the same bundle and depends on it; `judo-tatami-workflow` and `judo-services-model-bundle-deployer` (imports `PersistedQueryModel`) depend on it.
- The `pom.xml` verify list got `judo-tatami-asm2query`, `judo-services-expression`, `-query`, `-persistence` (46 features pass).
- A standalone Karaf with only the dao/deployer features also needs `antlr3` (no feature of the platform pulls it except `judo-services-application-index`), `http` and `serviceRequirements=disable`; see `judo-platform-itest` `PersistedQueryModelKarafTest`.

## Zeta feature

- NEW `judo-zeta` (version `${judo-zeta-version}`, property in `judo-platform/pom.xml`). Bundles `hu.blackbelt.judo.zeta` annotations, common, validation-core, transformation-core. Requires `eclipse-emf`, `guava-33`, `gson`.
- Referenced by `judo-meta-asm/-psm/-measure/-rdbms/-keycloak/-query` and `judo-tatami-esm2psm/-psm2asm/-psm2measure/-asm2rdbms/-asm2keycloak/-rdbms2liquibase/-validation-psm/-workflow`. Their Zeta-branch bundles import `hu.blackbelt.judo.zeta.*`.

## Epsilon-free core

- `epsilon-runtime` only on the `-etl` features. Removed from `judo-meta-script-asm`: judo-meta-script adapter-script-asm/-esm manifests no longer import Epsilon (6 unused Import-Package entries dropped; `model` keeps Require-Bundle, not pulled by this feature). Platform must pin a judo-meta-script build with that fix; released 1.0.2.20260511 develop still imports Epsilon mandatory.
- `judo-tatami-core` now requires `apache-commons-lang3` + `apache-commons-io`: formerly reached only via `epsilon-runtime` → eclipse-epsilon. asm2rdbms imports commons.lang3; script2operation imports commons.io [1.4,2) satisfied by commons-io 2.x export 1.4.9999.
- `judo-services-sdk` requires `jackson-core` (bundles jackson-annotations): generated SDK model bundles import `com.fasterxml.jackson.annotation`, formerly reached only via `epsilon-runtime` → eclipse-epsilon → jackson-jaxrs. Found by `judo-platform-itest` in CI (`karaf:verify` cannot see model bundles). See change: split-etl-artifacts.
- NOT on `judo-meta-script`, `judo-platform-core`, `judo-tatami-util`, `judo-tatami-asm2expression`, `-asm2script`, `-rdbms2liquibase`, `-validation-psm/-asm/-esm/-expression-asm`.
- XML closure (ElementTree): `judo-tatami-workflow`, `judo-meta-script-asm`, `judo-platform-core/-default/-all` have 0 Epsilon. Only `judo-platform-etl` / `judo-tatami-etl` umbrellas bring it.

## Optional ETL features (all `install="false"`, after `judo-tatami-workflow`)

- `judo-tatami-util-etl` — ETL trace helpers bundle.
- 12 `<core feature>-etl`: esm2psm, psm2asm, psm2measure, asm2rdbms, asm2keycloak, rdbms2liquibase, validation-psm/-asm/-esm/-expression-asm/-expression-psm/-expression-esm. Each = core feature + `judo-tatami-util-etl` + `epsilon-runtime` + `-etl` bundle (e.g. `judo-tatami-validation-esm-etl` → bundle `judo-tatami-esm-validation-etl`).
- Umbrella `judo-platform-etl` = all 12 `-etl` features.
- JSL add-ons (`judo-tatami-jsl-*-etl`) are NOT in these features.

## Mode selection

ETL bundles register engines in `EtlEngineRegistry` via DS; mode must also be ETL: system property `judo.transformation.mode=ETL` or `etc/hu.blackbelt.judo.tatami.transformation.cfg` with `mode = ETL` (read by `TransformationModeConfiguration`). Install `judo-platform-etl` first. Property beats cfg. Comment above the block in `feature.xml` documents this.

## `pom.xml` verify list

- `verify-feature` entries `judo-platform-core`, `judo-tatami-workflow`, `judo-zeta`, the 12 `-etl`, `judo-tatami-util-etl`, `judo-platform-etl` sit in the ACTIVE part, after the pre-existing `<!-- ... -->` block that disables most entries.
- `karaf:verify` passes: 42/42, 0 failures. Earlier healthcheck failure (`runtime.core.security`) was a cascade of the missing Zeta bundles, fixed by `judo-zeta`.

See change: split-etl-artifacts.

## Persistence installs no Epsilon (rdbms-incremental-without-epsilon)

- `judo-services-persistence` has no `epsilon-runtime` feature. Stopgap (feature + mandatory `hu.blackbelt.epsilon.runtime.execution.impl` bundle import) reverted in group 5.
- Reason: startup schema check (`LiquibaseModelDataSourcePrehook` -> `CheckRdbmsModelCompatibility`) runs Java `RdbmsIncrementalTransformation` from `judo-meta-rdbms` (pinned feature build); loads no Epsilon class.
- `judo-platform-core` carries 0 Epsilon again. Epsilon only on `-etl` features.
- Guard: `SchemaCompatibilityKarafTest.t01` (TP-32) asserts no `hu.blackbelt.epsilon*` / `org.eclipse.epsilon*` bundle after installing the persistence feature; `karaf:verify` on `judo-platform-core`.
- Prerequisites formerly via `epsilon-runtime` (commons-lang3, commons-io, jackson-core) are explicit features already (see Epsilon-free core above).
See change: rdbms-incremental-without-epsilon.

- **JNG-6488** Guava/Guice features: `guava-33` (was `guava-30`), `guice` = `guice-6`.
- **JNG-6548** Karaf 4.5, Jakarta. CXF features from `apache-cxf-features` of `karaf-features`, CXF 4 has none. Feature `activation` of Karaf is `jakarta.activation` now: features with `jose4j` add `javax.activation` bundle themselves. `osgi-email` adds `javax.servlet-api` for Handlebars. Felix health check core 2.3.0 needs `org.osgi.service.condition`, web console plugin 2.2.0 needs OWASP encoder. `judo-services-healthcheck` adds `jakarta.ws.rs-api`.
- **JNG-6548** Spring stays 5.3: Karaf 4.5 has only Spring 6. `pom.xml` copies `spring-legacy` 4.4.8 without `<repository>` lines (they bring Karaf 4.4 and Jetty 9), attaches it with classifier `features-spring-legacy`. Offline distributions list it in `bootRepositories`, Karaf tests in `featuresRepositories`.
- **JNG-6548** `judo-platform-cxf-jaxrs` adds feature `http` and appends `resource.cache.maxEntries = 0` to `org.ops4j.pax.web`: cache of Jetty up to 12.1.16 answers parallel requests with 500 or wrong content (jetty.project#16234). Only this line: assembly appends text, port here would replace port of application. Remove with newer Jetty in Karaf.
- **JNG-6538** `judo-platform-pool-dbcp` and `judo-platform-pool-transx` removed: not installed since JNG-4419. Only `judo-platform-pool-hikari`.
- **JNG-6556** `judo-services-transaction-transx` and repository of Pax TransX removed: nobody used it. Karaf `enterprise` and `pax-jdbc` still refer to that repository; feature `transaction` of Karaf still brings `pax-transx-tm-api` and `-tm-geronimo` into distributions. Not ours, do not add repository again.
- **JNG-6564** `judo-services-keycloak-adapter-core` removed with the Keycloak libraries; `judo-services-security-keycloak-cxf` bundles `jose4j` itself, `judo-platform-security-keycloak` no longer requires it.
- **JNG-6524** `filestore-dependencies` uses feature `apache-commons-fileupload` instead of `commons-fileupload` 1.3.1 and `commons-io` 2.6 bundles.

## Keycloak admin client

- NEW `judo-platform-keycloak-admin`: bundle `judo-runtime-core-keycloak-admin` + `jackson-objectmapper`. Optional, no default feature refers to it. For applications that manage Keycloak themselves (RackInspect, ubives). See change: JNG-6582
