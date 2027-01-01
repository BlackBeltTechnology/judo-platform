# AGENTS.md — `judo-platform-services/judo-services-persistence-postgresql/src/main/resources/liquibase`

Liquibase assets for PostgreSQL: the init changelog that adds min/max uuid support and the model-store table changelog.

| File | Purpose |
| --- | --- |
| `create-min-max.sql` | Liquibase SQL: PL/pgSQL functions `min_uuid` and `max_uuid`, and aggregates `min(uuid)` and `max(uuid)`. `max_uuid` returns `$1` in both branches of its `<` check, so for two non-null values it returns the first argument, not the larger one; `max(uuid)` thus keeps the first non-null value. |
| `postgresql-init-changelog.xml` | Changelog that includes `create-min-max.sql` relative to itself. ModelDataSourcePostgresqlInitTracker runs it for each tracked DataSource that has a target name. |
| `postgresql-model-store-changelog.xml` | Changelog with `${table-name}` placeholder. Creates the model store table with `NAME`, `TYPE`, `VERSION`, `DATA`, `SIZE` and `CREATE_TIME`, primary key on NAME, TYPE and VERSION, and index `${table-name}_TIME_IDX`. `VERSION` is declared `nullable=true` but is a primary key column, which PostgreSQL makes NOT NULL. |
