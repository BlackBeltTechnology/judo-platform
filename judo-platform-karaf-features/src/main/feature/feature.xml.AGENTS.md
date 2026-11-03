# `feature.xml`

Platform Karaf feature descriptor (`judo-platform-${project.version}`). Validated by `verify-feature` (list in `../../../pom.xml`).

## Zeta feature

- NEW `judo-zeta` (version `${judo-zeta-version}`, property in `judo-platform/pom.xml`). Bundles `hu.blackbelt.judo.zeta` annotations, common, validation-core, transformation-core. Requires `eclipse-emf`, `guava-30`, `gson`.
- Referenced by `judo-meta-asm/-psm/-measure/-rdbms/-keycloak/-query` and `judo-tatami-esm2psm/-psm2asm/-psm2measure/-asm2rdbms/-asm2keycloak/-rdbms2liquibase/-validation-psm/-workflow`. Their Zeta-branch bundles import `hu.blackbelt.judo.zeta.*`.

## Epsilon-free core

- `epsilon-runtime` only on the `-etl` features and on `judo-meta-script-asm`. Reason: released judo-meta-script <= 1.0.2 `script.model.adapter.asm` imports Epsilon MANDATORY. Zeta-branch meta-script has no Epsilon in main code; drop it from `judo-meta-script-asm` then.
- NOT on `judo-meta-script`, `judo-platform-core`, `judo-tatami-util`, `judo-tatami-asm2expression`, `-asm2script`, `-rdbms2liquibase`, `-validation-psm/-asm/-esm/-expression-asm`.
- XML closure (ElementTree): `judo-platform-core/-default/-all` have 0 Epsilon. `judo-tatami-workflow` reaches Epsilon only via `judo-meta-script-asm` (released metamodel). `judo-platform-etl` brings it.

## Optional ETL features (all `install="false"`, after `judo-tatami-workflow`)

- `judo-tatami-util-etl` — ETL trace helpers bundle.
- 12 `<core feature>-etl`: esm2psm, psm2asm, psm2measure, asm2rdbms, asm2keycloak, rdbms2liquibase, validation-psm/-asm/-esm/-expression-asm/-expression-psm/-expression-esm. Each = core feature + `judo-tatami-util-etl` + `epsilon-runtime` + `-etl` bundle (e.g. `judo-tatami-validation-esm-etl` → bundle `judo-tatami-esm-validation-etl`).
- Umbrella `judo-platform-etl` = all 12 `-etl` features.
- JSL add-ons (`judo-tatami-jsl-*-etl`) are NOT in these features.

## Mode selection

ETL bundles register engines in `EtlEngineRegistry` via DS; mode must also be ETL: system property `judo.transformation.mode=ETL` or `etc/hu.blackbelt.judo.tatami.transformation.cfg` with `mode = ETL` (read by `TransformationModeConfiguration`). Install `judo-platform-etl` first. Property beats cfg. Comment above the block in `feature.xml` documents this.

## `pom.xml` verify list

- `verify-feature` entries `judo-platform-core`, `judo-tatami-workflow`, `judo-zeta`, the 12 `-etl`, `judo-tatami-util-etl`, `judo-platform-etl` sit in the ACTIVE part, after the pre-existing `<!-- ... -->` block that disables most entries.
- `karaf:verify` passes: 42 features, 0 failures. Earlier healthcheck failure (`runtime.core.security`) was a cascade of the missing Zeta bundles, fixed by `judo-zeta`.

See change: split-etl-artifacts.
