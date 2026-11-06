# AGENTS.md — `judo-platform-config-templates/.../judo-platform-config-templates`

Only the files changed by persisted-query-model are listed; the other `.template` / `.xml` pairs are described in the module README.

| File | Purpose |
|---|---|
| `hu.blackbelt.judo.services.dao.rdbms.osgi.RdbmsDaoActivator.template` | Adds `queryModelMode = ${queryModelMode!"auto"}` (env `JUDO_PLATFORM_QUERY_MODEL_MODE`). See change: persisted-query-model. |
| `hu.blackbelt.judo.services.dao.rdbms.osgi.RdbmsDaoActivator.xml` | Condition only (the mapper schema has no property element); comment documents `queryModelMode`. See change: persisted-query-model. |
| `hu.blackbelt.judo.services.dao.rdbms.osgi.SingleDatasourceRdbmsDaoActivator.template` | Same `queryModelMode` entry. See change: persisted-query-model. |
| `hu.blackbelt.judo.services.dao.rdbms.osgi.SingleDatasourceRdbmsDaoActivator.xml` | Condition only; comment documents `queryModelMode`. See change: persisted-query-model. |
