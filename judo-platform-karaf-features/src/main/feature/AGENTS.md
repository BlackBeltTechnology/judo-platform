# judo-platform-karaf-features/src/main/feature — Karaf feature descriptors

| File | Purpose |
|---|---|
| `feature-required-capabilities.xml` | Required-capabilities descriptor; not reviewed or changed by split-etl-artifacts. |
| `feature-sdk.xml` | SDK-flavour feature descriptor; not reviewed or changed by split-etl-artifacts. |
| `feature.xml` | Platform feature descriptor; core/default/all/workflow + `judo-meta-script-asm` features are Epsilon-free (ZETA). Optional `install="false"` ETL features + umbrella `judo-platform-etl`. → see `feature.xml.AGENTS.md` See change: split-etl-artifacts. New `judo-tatami-asm2query` feature (`${judo-tatami-version}`, bundle `${judo-tatami-base-version}`); `judo-services-expression` / `-persistence` / `judo-tatami-workflow` / `judo-services-model-bundle-deployer` depend on it; `judo-runtime-core-expression` bundle dropped. See change: persisted-query-model. `judo-services-persistence` also requires `epsilon-runtime` (stopgap: RdbmsIncremental is ETL until group 5; comment `JNG-6446 stopgap`); bundle import is mandatory so `karaf:verify` fails if it is dropped. See change: rdbms-incremental-without-epsilon (stopgap). |

Doc discipline: see repo root `../../../../AGENTS.md`.
