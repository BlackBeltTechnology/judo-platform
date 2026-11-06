# AGENTS.md — `judo-services-model-bundle-deployer/src/test/.../deployer`

| File | Purpose |
|---|---|
| `BundleModelHolderTest.java` | Holder tests: locator not opened, absent artifact, digests (complete file, `none` without measure), TP-58 (extraction config `resolveOnlyCurrentLambdaScope=false` captured, no binding added, every `QueryModelInfo` expression reference resolves to an object present before the extraction), TP-63 holder part (true-built, no query file, bindings kept). 10 tests. See change: persisted-query-model. |
| `BundleModelRegistrationsTest.java` | `PersistedQueryModel` registered before / unregistered after the model services, service props (name, digests), no service without artifact. 4 tests. See change: persisted-query-model. |
| `ModelBundleFixture.java` | Northwind ASM/measure/expression/query bytes written like `DefaultWorkflowSave` (query last, stamped digests), `Bundle` mock serving them under `model/` (counting `URLStreamHandler` for the query file), binding count / object identity helpers. See change: persisted-query-model. |

Sub-directory: `traces/` (`ZetaJsonTraceSupportTest`).
