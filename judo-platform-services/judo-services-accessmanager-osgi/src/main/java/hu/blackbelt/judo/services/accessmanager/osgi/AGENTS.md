# AGENTS.md — `judo-platform-services/judo-services-accessmanager-osgi/src/main/java/hu/blackbelt/judo/services/accessmanager/osgi`

OSGi entry point of the access manager service. Its `component` subpackage holds the DS components it configures.

| File | Purpose |
| --- | --- |
| `AccessManagerServiceActivator.java` | DS component `AccessManagerServiceActivator` (`ConfigurationPolicy.REQUIRE`) implementing `TrackerBasedComponentConfigurator<AsmModel>`. `Config.targetDatasourceModelName` is read in `getPIDs`: when it equals the model name, no PIDs are returned, so no access manager components are created. `config` is null until `start` runs. `@Slf4j` and the `DefaultAccessManager` import are unused. |
