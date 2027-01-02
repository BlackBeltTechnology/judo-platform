# AGENTS.md — `judo-platform-services/judo-services-model-bundle-deployer/src/test/java/hu/blackbelt/judo/services/model/bundle/deployer/traces`

Test directory for the Zeta JSON transformation trace support used by the model bundle deployer.

| File | Purpose |
| --- | --- |
| `ZetaJsonTraceSupportTest.java` | JUnit 5 test. `@BeforeAll` generates Northwind demo files with the Zeta psm2asm, asm2rdbms and asm2keycloak steps. Tests check `ZetaJsonTraceSupport.isJson` and reload traces against the saved models. `firstNonBlank` reads from the stream after `isJson`. The trace classes are used without import, so they must be in the same package. |
