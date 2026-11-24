# Change: rdbms-incremental-without-epsilon (judo-platform, stopgap + group 5 revert)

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

## What changes (group 5: stopgap reverted)
- `judo-meta-rdbms-version` pinned to the Epsilon-free `RdbmsIncrementalTransformation` build.
- `judo-services-persistence` no longer requires `epsilon-runtime` and no longer imports the Epsilon package; the
  classifier (1.3) stays. `karaf:verify` passes with no `epsilon-runtime` resolved by `judo-platform-core` / persistence.
- `SchemaCompatibilityKarafTest` t01 (TP-32) asserts no `hu.blackbelt.epsilon*` / `org.eclipse.epsilon*` bundle after
  installing the persistence feature, then the TP-29 flow registers `SchemaIsReady`. The TP-37 upgrade case is dropped
  (it needs the stopgap).

The last judo-platform version carrying the stopgap is recorded in the PR and release notes.

## Impact
judo-platform only. No API removed. Rollback: `git revert` the merge commit.
