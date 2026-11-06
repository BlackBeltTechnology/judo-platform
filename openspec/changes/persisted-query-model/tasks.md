# Tasks

Folded from the master change `openspec/changes/persisted-query-model` (judo-ng superproject), module `judo-platform` (rank 10).

## 1. OSGi runtime wiring

- [x] 1.1 `BundleModelHolder` digests ASM, measure and expression model while loading them, passes a
  `JqlExpressionBuilderConfig` with lambda `false` to its `AsmJqlExtractor` (D4), and locates
  `model/<name>-query.model` (supplier, not read). Verify: a unit test with a bundle carrying and not carrying
  the file; the extraction config is `false`; over a `false`-built expression model the extraction adds no
  binding, and every `QueryModelInfo` expression reference resolves to an object present before it; a
  pre-change bundle (`true`-built, no query file) builds at boot as today.
- [x] 1.2 `BundleModelRegistrations` registers `PersistedQueryModel` (with the model-name property) **before**
  the model services and unregisters it after them. **Both** `RdbmsDaoActivator` and
  `SingleDatasourceRdbmsDaoActivator` add the `persistedQueryModel.target` filter and propagate
  `queryModelMode` from their configuration: the `PIDS` entry for `QueryFactoryComponent` (today `emptySet()`)
  names it, both `Config` interfaces get the attribute, and `judo-platform-config-templates` gets it in both the
  `.template` and the `.xml` files. Verify: tests assert the registration and unregistration order and the
  per-model filters and mode for both activators; `PlatformTemplatedConfigSetTest` stays green.
- [x] 1.3 `QueryFactoryComponent`: an optional static `PersistedQueryModel` reference, the `queryModelMode`
  property and `QueryModelLoadOrBuild`; the build fallback stays the existing build from the holder's (now
  lambda-`false`) expression model. Verify:
  component tests under each mode × present / absent / corrupt / stale, and two model bundles each restoring
  their own artifact.

## 2. Karaf packaging

- [x] 2.1 `judo-platform-karaf-features` `feature.xml`: add a dedicated feature `judo-tatami-asm2query`, modelled on
  `judo-tatami-asm2expression`'s (meta asm, expression, expression-asm, measure, jql, query, tatami-core).
  `judo-services-expression` drops its `judo-runtime-core-expression` bundle (module removed) and, with
  `judo-services-persistence` and `judo-tatami-workflow`, depends on it. The new feature follows the precedent's
  version split (`${judo-tatami-version}` feature version, `${judo-tatami-base-version}` bundle). Verify: the
  features resolve and the platform's Karaf itest boots.

## 3. Documentation

- [x] 3.1 Documentation: spec deltas `model-deployment`, `dao-persistence` and `karaf-packaging`, the
  `queryModelMode` property docs, and `AGENTS.md` rows. Verify: `openspec validate` in the platform store.

## 4. Tests

- [x] Add itest test: OSGi several model bundles restore their own — copy harness glue from runtime/judo-platform/judo-platform-itest/src/main/java/hu/blackbelt/runtime/judo/platform/itest/CRUD_Special_MeasureFilter.java (Karaf itest scenario; unit rows: new src/test set in the bundle module, see test-plan "New infra"); Triple: two model bundles A and B, each carrying its query artifact / Karaf deploy / two `QueryFactory` services; INFO restored for A and B; no digest WARN; each factory's `QueryModelInfo.modelName` matches its bundle (test-plan #TP-26)
- [x] Add unit test: OSGi holder extracts with lambda=false, adds no binding — copy harness glue from runtime/judo-platform/judo-platform-itest/src/main/java/hu/blackbelt/runtime/judo/platform/itest/CRUD_Special_MeasureFilter.java (Karaf itest scenario; unit rows: new src/test set in the bundle module, see test-plan "New infra"); Triple: model bundle with a `false`-built `-expression.model` / `BundleModelHolder` load / extraction config `resolveOnlyCurrentLambdaScope=false` (captured); binding count unchanged by its extraction; every `QueryModelInfo` expression reference resolves to an object present before the extraction (test-plan #TP-58)
- [x] Add unit test: pre-change model bundle builds at boot — copy harness glue from runtime/judo-platform/judo-platform-itest/src/main/java/hu/blackbelt/runtime/judo/platform/itest/CRUD_Special_MeasureFilter.java (Karaf itest scenario; unit rows: new src/test set in the bundle module, see test-plan "New infra"); Triple: model bundle built before this change: `true`-built `-expression.model`, no `-query.model` / `BundleModelHolder` load, `QueryFactoryComponent` activation in `auto` / builds at boot; binding count unchanged by the holder's extraction; INFO "query artifact absent" (test-plan #TP-63)
- [x] Add itest test: OSGi per-model mode via both activators — copy harness glue from runtime/judo-platform/judo-platform-itest/src/main/java/hu/blackbelt/runtime/judo/platform/itest/CRUD_Special_MeasureFilter.java (Karaf itest scenario; unit rows: new src/test set in the bundle module, see test-plan "New infra"); Triple: model A with `queryModelMode=load` (config template), model B `auto`, both models' artifacts valid / deploy via both `RdbmsDaoActivator` and `SingleDatasourceRdbmsDaoActivator` / A and B restored; corrupting B's artifact → B falls back, A unaffected (test-plan #TP-44)
- [x] Add itest test: OSGi component lifecycle: single activation — copy harness glue from runtime/judo-platform/judo-platform-itest/src/main/java/hu/blackbelt/runtime/judo/platform/itest/CRUD_Special_MeasureFilter.java (Karaf itest scenario; unit rows: new src/test set in the bundle module, see test-plan "New infra"); Triple: model bundle with artifacts / deploy, then undeploy / `QueryFactoryComponent` activated exactly once on deploy; no re-activation before model services unregister on undeploy (test-plan #TP-45)
- [x] Add itest test: Karaf features resolve, platform itest restores — copy harness glue from runtime/judo-platform/judo-platform-itest/src/main/java/hu/blackbelt/runtime/judo/platform/itest/CRUD_Special_MeasureFilter.java (Karaf itest scenario; unit rows: new src/test set in the bundle module, see test-plan "New infra"); Triple: platform Karaf features including `judo-tatami-asm2query` / `judo-platform-itest` boot with a model bundle carrying the artifacts / all features resolve; `QueryFactory` service registered with INFO restored (test-plan #TP-53)
