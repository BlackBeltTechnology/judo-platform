# AGENTS.md — `judo-platform-itest/src/test/.../itest/start`

Pax Exam Karaf itest of the platform start (profile `-Pitest`; surefire JUnit 4 provider).

| File | Purpose |
|---|---|
| `PlatformStartKarafTest.java` | Installs `judo-platform-default` without application, `JUDO_PLATFORM_MODEL_PIPELINE=all-in-bundle`, `serviceRequirements=disable`. t01 every bundle started, fragments resolved. t02 `MANDATORY_COMPONENTS` active, no component with failed activation. t03 `/system/health.txt` answers 200 through Jakarta web server. t04 cache of Pax Web off (`resource.cache.maxEntries=0`, jetty.project#16234), port unchanged. Finds missing `Import-Package`, which compiler does not. See change: karaf45-jakarta-runtime (TP-1). |
