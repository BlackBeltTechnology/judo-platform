# AGENTS.md — `judo-services-dao-rdbms-osgi/src/test/.../osgi/component`

| File | Purpose |
|---|---|
| `LogCapture.java` | Captures INFO+ events of one class' logger (the `QueryModelLoadOrBuild` decision). |
| `ModelFixture.java` | Northwind (`demo`) or tiny model files (ASM, measure, expression, query) written like `DefaultWorkflowSave`; live models loaded like the holder; locator and service properties like `BundleModelRegistrations`. |
| `QueryFactoryComponentTest.java` | Component under mode (`auto`/`load`/`build`) x artifact (valid/absent/corrupt/stale) = 12 rows, INFO/WARN contract, default and unknown mode, two model bundles restoring their own artifact (TP-26 unit part), foreign artifact not used, TP-63 component part (true-built, no artifact, builds, INFO), single activation / deactivation (TP-45 unit part), reference bind/unbind. 21 tests. See change: persisted-query-model. |
