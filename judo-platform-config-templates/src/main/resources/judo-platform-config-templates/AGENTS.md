# AGENTS.md — `judo-platform-config-templates/.../judo-platform-config-templates`

No template for `org.apache.felix.hc.core.impl.monitor.HealthCheckMonitor`: it waits for checks in `ForkJoinPool.commonPool`, JDK HTTP client needs same pool, all checks time out. See change: JNG-6570.

Only the files changed by persisted-query-model, JNG-6538, JNG-6539, JNG-6540 and JNG-6556 are listed; the other `.template` / `.xml` pairs are described in the module README.

| File | Purpose |
|---|---|
| `hu.blackbelt.judo.services.application.index.WebApplicationIndexServletBundleTracker.xml` | Condition `webApplicationIndex` (default true); false = no configuration, so no index page. Was `.xml.xml`, which the mapper ignored. See change: JNG-6539. |
| `hu.blackbelt.judo.services.dao.rdbms.osgi.RdbmsDaoActivator.template` | Adds `queryModelMode = ${queryModelMode!"auto"}` (env `JUDO_PLATFORM_QUERY_MODEL_MODE`). See change: persisted-query-model. |
| `hu.blackbelt.judo.services.dao.rdbms.osgi.RdbmsDaoActivator.xml` | Condition only (the mapper schema has no property element); comment documents `queryModelMode`. See change: persisted-query-model. |
| `hu.blackbelt.judo.services.dao.rdbms.osgi.SingleDatasourceRdbmsDaoActivator.template` | Same `queryModelMode` entry. See change: persisted-query-model. |
| `hu.blackbelt.judo.services.dao.rdbms.osgi.SingleDatasourceRdbmsDaoActivator.xml` | Condition only; comment documents `queryModelMode`. See change: persisted-query-model. |
| `hu.blackbelt.judo.services.persistence.hsqldb.LiquibaseModelToEmbeddedHsqlDatabaseServiceTracker.template` | Database + pool settings. `rdbmsDbPool`: `hikari` (default) or `none`; other value → `#stop`, mapper logs error, no database config. Same for `managedDatasourceFactory` other than `none` (JNG-6556). See change: JNG-6538. `poolName` only when `hikariPoolName` is set, else HikariCP numbers the pools (JNG-6540). |
| `hu.blackbelt.judo.services.persistence.postgresql.LiquibaseModelToPostgresqlDatabaseServiceTracker.template` | Database + pool settings. `rdbmsDbPool`: `hikari` (default) or `none`; other value → `#stop`, mapper logs error, no database config. Same for `managedDatasourceFactory` other than `none` (JNG-6556). See change: JNG-6538. `poolName` only when `hikariPoolName` is set, else HikariCP numbers the pools (JNG-6540). |
