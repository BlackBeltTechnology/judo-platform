# AGENTS.md — `judo-platform-services/judo-services-security-osgi/src/main/java/hu/blackbelt/judo/services/security/osgi/component`

OSGi component that registers the path-based realm extractor.

| File | Purpose |
| --- | --- |
| `PathInfoRealmExtractorComponent.java` | `@Reference(GREEDY)` on `AsmModel`. `activate` builds `PathInfoRealmExtractor` and registers it as `RealmExtractor` with the component properties. `deactivate` unregisters it and swallows exceptions in an empty catch. |
