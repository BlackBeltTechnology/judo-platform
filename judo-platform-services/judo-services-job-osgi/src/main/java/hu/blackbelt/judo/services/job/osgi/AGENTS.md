# AGENTS.md — `judo-platform-services/judo-services-job-osgi/src/main/java/hu/blackbelt/judo/services/job/osgi`

OSGi wiring that starts `InitScriptExecutor` once per `AsmModel`.

| File | Purpose |
| --- | --- |
| `JobActivator.java` | `TrackerBasedComponentConfigurator<AsmModel>`. `getPIDs` returns `InitScriptExecutor` and drops it when the model name equals `targetDatasourceModelName`. `getAdditionalProperties` sets `asmModel.target`, `dispatcher.target` and the `*Ready.target` filters. |
