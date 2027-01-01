# judo-platform-karaf-features/src/main/feature — Karaf feature descriptors

| File | Purpose |
|---|---|
| `feature-required-capabilities.xml` | Required-capabilities descriptor; not reviewed or changed by split-etl-artifacts. JNG-6556: no Pax TransX `TransactionManager` capability. |
| `feature-sdk.xml` | SDK-flavour feature descriptor; not reviewed or changed by split-etl-artifacts. JNG-6548: CXF from `apache-cxf-features`, `judo-platform-default-sdk` declares capability `jakarta.ws.rs.core.Application`. JNG-6556: Pax TransX repository removed. |
| `feature.xml` | Platform feature descriptor; core/default/all/workflow + `judo-meta-script-asm` features are Epsilon-free (ZETA). Optional `install="false"` ETL features + umbrella `judo-platform-etl`. → see `feature.xml.AGENTS.md` See change: split-etl-artifacts. New `judo-tatami-asm2query` feature (`${judo-tatami-version}`, bundle `${judo-tatami-base-version}`); `judo-services-expression` / `-persistence` / `judo-tatami-workflow` / `judo-services-model-bundle-deployer` depend on it; `judo-runtime-core-expression` bundle dropped. See change: persisted-query-model. `judo-services-persistence` / `judo-platform-core` resolve no `epsilon-runtime` (stopgap reverted; check runs on Java `RdbmsIncrementalTransformation`). See change: rdbms-incremental-without-epsilon. |

Doc discipline: see repo root `../../../../AGENTS.md`.
