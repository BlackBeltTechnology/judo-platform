## Why

The OSGi runtime rebuilds the logical query model in `QueryFactoryComponent` on every model activation, re-parsing
JQL for the whole ASM model. This module is where the model bundle is loaded (`BundleModelHolder`), its services are
registered (`BundleModelRegistrations`) and the DAO components are wired (`RdbmsDaoActivator`,
`SingleDatasourceRdbmsDaoActivator`, `QueryFactoryComponent`), so it must locate the persisted `<name>-query.model`,
hand it to the shared load-or-build decision and package the new transformation bundle. See the master change
`openspec/changes/persisted-query-model` in the judo-ng superproject (design D4, D5, D9).

## What Changes

- `BundleModelHolder` digests the ASM, measure and expression model while loading them, extracts JQL with a
  `JqlExpressionBuilderConfig` whose lambda scope setting is `false` (over a `false`-built expression model the extraction adds no bindings; it does append template roots with new UUIDs, so every `QueryModelInfo` expression reference must resolve to an object present before it), and
  locates `model/<name>-query.model` as a stream supplier that is not read.
- `BundleModelRegistrations` registers a `PersistedQueryModel` service (with the model-name property) before the
  model services and unregisters it after them.
- `RdbmsDaoActivator` and `SingleDatasourceRdbmsDaoActivator` add the `persistedQueryModel.target` filter for
  `QueryFactoryComponent` and propagate `queryModelMode` from their configuration: the `PIDS` entry for
  `QueryFactoryComponent` (today `emptySet()`) names it, both `Config` interfaces get the attribute, and
  `judo-platform-config-templates` gets the property in both the `.template` and the `.xml` files
  (`PlatformTemplatedConfigSetTest` stays green).
- `QueryFactoryComponent` gets an optional static `PersistedQueryModel` reference and the `queryModelMode`
  property, and decides through `QueryModelLoadOrBuild`; the build fallback is the existing build from the holder's
  (now lambda `false`) expression model.
- `judo-platform-karaf-features` `feature.xml` gets a dedicated feature `judo-tatami-asm2query`, following the
  precedent's version split (`${judo-tatami-version}` feature version, `${judo-tatami-base-version}` bundle); the
  features `judo-services-expression`, `judo-services-persistence` and `judo-tatami-workflow` depend on it, and
  `judo-services-expression` drops its `judo-runtime-core-expression` bundle (module removed).
- **BREAKING (packaging):** the platform targets `judo-runtime-core` after the removal of
  `judo-runtime-core-expression`; the `judo-services-expression` feature drops the removed bundle and depends on the `judo-tatami-asm2query`
  feature instead.
  The legacy `runtime/judo-services` is not touched.

## Capabilities

### New Capabilities
<!-- None: all behaviour extends existing platform capabilities. -->

### Modified Capabilities
- `model-deployment`: `BundleModelHolder` lambda `false` extraction and digests, query artifact location, and
  `PersistedQueryModel` registration order in `BundleModelRegistrations`.
- `dao-persistence`: `QueryFactoryComponent` restore-or-build, the `persistedQueryModel.target` filter and
  `queryModelMode` propagation in both DAO activators (`PIDS` entry, both `Config` interfaces, config templates).
- `karaf-packaging`: the `judo-tatami-asm2query` feature (with its version split), the features that depend on
  it, and `judo-services-expression` dropping the removed bundle.

## Impact

- **Files / packages:** `judo-platform-services/judo-services-model-bundle-deployer` (`BundleModelHolder`,
  `BundleModelRegistrations`), `judo-platform-services/judo-services-dao-rdbms-osgi` (`QueryFactoryComponent`,
  `RdbmsDaoActivator`, `SingleDatasourceRdbmsDaoActivator`), `judo-platform-config-templates`,
  `judo-platform-karaf-features/src/main/feature/feature.xml`, `judo-platform-itest`, and `AGENTS.md` rows.
- **Dependencies:** `judo-tatami-asm2query` (`judo-tatami-base`, rank 7) and `judo-runtime-core-query`
  (`QueryModelLoadOrBuild`, rank 8). Rank 10, built after both.
- **Compatibility:** model bundles without `model/<name>-query.model` build the query model as before; a bundle with
  a stale or corrupt file falls back in `auto` mode. Per-model `queryModelMode` defaults to `auto`.
- **Rollback:** set `queryModelMode=build` per model, or leave the file out of the model bundle. No database or
  schema impact.
