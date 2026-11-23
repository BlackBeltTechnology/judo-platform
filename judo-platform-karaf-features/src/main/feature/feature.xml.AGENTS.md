# `feature.xml`

Platform Karaf feature descriptor (`judo-platform-${project.version}`). Validated by `verify-feature` (list in `../../../pom.xml`).

## Query transformation feature (persisted-query-model)

- NEW `judo-tatami-asm2query` (version `${judo-tatami-version}`, bundle `${judo-tatami-base-version}`, modelled on `judo-tatami-asm2expression`): features `judo-meta-asm`, `-expression`, `-expression-asm`, `-measure`, `-jql`, `-query`, `judo-tatami-core`, plus `judo-tatami-asm2expression` and `apache-commons-lang3` (the bundle imports `hu.blackbelt.judo.tatami.asm2expression`, `org.apache.commons.lang3`).
- `judo-services-expression` drops the `judo-runtime-core-expression` bundle (module removed) and depends on it; `judo-services-persistence` drops the same bundle and depends on it; `judo-tatami-workflow` and `judo-services-model-bundle-deployer` (imports `PersistedQueryModel`) depend on it.
- The `pom.xml` verify list got `judo-tatami-asm2query`, `judo-services-expression`, `-query`, `-persistence` (46 features pass).
- A standalone Karaf with only the dao/deployer features also needs `antlr3` (no feature of the platform pulls it except `judo-services-application-index`), `http` and `serviceRequirements=disable`; see `judo-platform-itest` `PersistedQueryModelKarafTest`.

## Zeta feature

- NEW `judo-zeta` (version `${judo-zeta-version}`, property in `judo-platform/pom.xml`). Bundles `hu.blackbelt.judo.zeta` annotations, common, validation-core, transformation-core. Requires `eclipse-emf`, `guava-30`, `gson`.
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

## Persistence requires Epsilon (rdbms-incremental-without-epsilon, stopgap)

- `judo-services-persistence` gets `<feature>epsilon-runtime</feature>` with comment `JNG-6446 stopgap: RdbmsIncremental is ETL until rdbms-incremental-without-epsilon group 5`.
- Reason: startup schema check (`LiquibaseModelDataSourcePrehook` -> `CheckRdbmsModelCompatibility`) runs the ETL; `judo-platform-core` carries no Epsilon since JNG-6349.
- `judo-platform-core` includes the feature, so it carries Epsilon while the stopgap is in force.
- Guard: `judo-services-persistence` bundle imports `hu.blackbelt.epsilon.runtime.execution.impl` without `resolution:=optional`; dropping the feature makes `karaf:verify` fail (TP-34).
- Revert in group 5 of the master change. See change: rdbms-incremental-without-epsilon (stopgap).
