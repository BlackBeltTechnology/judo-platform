# AGENTS.md — `judo-services-model-bundle-deployer/.../deployer`

Loads the models of a model bundle (`Judo-Models` header) and registers them as OSGi services.

| File | Purpose |
|---|---|
| `AnsiColor.java` | Console colour helper for log lines. |
| `BundleModelHolder.java` | Loads `model/<name>-*.model` of the bundle. Digests ASM, measure and expression file while loading (`asmDigest`, `measureDigest` = `none` without measure model, `expressionDigest`; SHA-256 of complete bytes, stream drained after the load, `QueryModelPersistence.DigestInputStream`). Locates `model/<name>-query.model` as `PersistedQueryModel` (stream supplier never invoked here; `persistedQueryModel` Optional). Extracts JQL through `AsmJqlExtractor` with `extractionConfig()` = `resolveOnlyCurrentLambdaScope=false` (design D4): over a false-built expression model it adds no binding, only template roots. Package-private ctor takes a `JqlExtractorFactory` seam for tests. Tests `BundleModelHolderTest`. See change: persisted-query-model. |
| `BundleModelRegistrations.java` | Registers/unregisters model services. `registerModels` registers `PersistedQueryModel` FIRST (props `name`, `asmDigest`, `measureDigest`, `expressionDigest`; constants `PERSISTED_QUERY_MODEL_NAME`, `ASM_DIGEST`, `MEASURE_DIGEST`, `EXPRESSION_DIGEST`), `unregisterModels` unregisters it LAST (static optional reference of `QueryFactoryComponent` must neither miss it at activation nor re-activate on undeploy). No service for a bundle without the file. Tests `BundleModelRegistrationsTest`. See change: persisted-query-model. |
| `ModelBundleTracker.java` | DS component tracking bundles with `Judo-Models`; builds holder + registrations per model. Unchanged. |

Sub-directory: `traces/` (see its `AGENTS.md`).

Doc discipline: see the repo root `AGENTS.md`.
