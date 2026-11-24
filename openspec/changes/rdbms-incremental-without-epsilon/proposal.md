# Change: rdbms-incremental-without-epsilon (judo-platform, stopgap)

Jira JNG-6446 (parent JNG-6440, item 1). Master change: `openspec/changes/rdbms-incremental-without-epsilon/` in the
judo-ng superproject (design D1, D2). This store holds the judo-platform slice only.

## Why
The startup schema compatibility check (`LiquibaseModelDataSourcePrehook` → `CheckRdbmsModelCompatibility`) needs
Epsilon while `RdbmsIncremental` is still an ETL transformation, but `judo-platform-core` carries no Epsilon since
JNG-6349. On an existing schema the check throws `NoClassDefFoundError`, which escapes the retry, is logged as a model
difference, and `SchemaIsReady` is never registered.

## What changes (stopgap, group 1 only)
- `judo-services-persistence` feature requires `epsilon-runtime`; the bundle imports
  `hu.blackbelt.epsilon.runtime.execution.impl` mandatorily, so dropping the feature fails `karaf:verify` / install.
- The pre-hook sorts a failed check: any `Error` in the cause chain → `RDBMS schema compatibility check could not run`;
  otherwise the existing `Could not find compatible schema model`.
- New Karaf itest `SchemaCompatibilityKarafTest` (first start, identical restart, changed restart, stopgap upgrade).

The stopgap is reverted by group 5 of the master change once `judo-meta-rdbms` has an Epsilon-free check.

## Impact
judo-platform only. No API removed. Rollback: `git revert` the merge commit.
