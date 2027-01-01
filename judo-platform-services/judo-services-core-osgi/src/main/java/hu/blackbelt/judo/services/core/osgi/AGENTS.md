# AGENTS.md — `judo-platform-services/judo-services-core-osgi/src/main/java/hu/blackbelt/judo/services/core/osgi`

Core OSGi base for model-driven DS components. A tracker watches source services (for example `AsmModel`) and creates factory configurations for each configurator, keyed by model name.

| File | Purpose |
| --- | --- |
| `TrackerBasedComponentActivator.java` | Generic DS component `TrackerBasedComponentActivator<T>`. `install`/`uninstall` create and delete factory configurations via `ConfigurationAdmin`, tagged `.__createdBy`. `registerManagedComponent` logs `IOException` and continues. `name` goes unescaped into the LDAP filter of `unregisterManagedComponent`. `DEFAULT_TARGET_NAME_PROPERTY_KEY` is `judo.model.name`. |
| `TrackerBasedComponentConfigurator.java` | Interface `TrackerBasedComponentConfigurator<T>`: required `getPIDs(T)`, optional defaults for `getAdditionalProperties`, `getTargetNamePropertyKey`, `registerCustomServices`, `unregisterCustomServices`. `getPidProperties` throws a NullPointerException for a PID not in `allPids` when `props` has entries, and for a null value of a key it keeps. |
