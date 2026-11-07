# AGENTS.md — `judo-services-model-bundle-deployer/.../deployer/traces`

Trace types the model-bundle deployer rebuilds from `model/<name>-asm2*.model` bundle entries.

| File | Purpose |
|---|---|
| `Asm2KeycloakTransformationTrace.java` | ASM→Keycloak trace. `fromModelsAndTrace` loads JSON (Zeta, via `ZetaJsonTraceSupport`) or XMI (ETL). See change: split-etl-artifacts. |
| `Asm2RdbmsTransformationTrace.java` | ASM→RDBMS trace per dialect. `fromModelsAndTrace` loads JSON (Zeta) or XMI; tatami's Zeta asm2rdbms path currently writes XMI. See change: split-etl-artifacts. |
| `ZetaJsonTraceSupport.java` | `markable`/`isJson` peek first non-blank char (`{` → JSON, BOM skipped, stream reset); `load` reads tatami-core `ZetaTraceLoader` entries into source→targets map, one target per source (identity). Needs gson ≥ 2.8.6 (Karaf feature 2.13.1). Test `ZetaJsonTraceSupportTest` (Northwind demo, real Zeta traces saved like `DefaultWorkflowSave`). See change: split-etl-artifacts. |
