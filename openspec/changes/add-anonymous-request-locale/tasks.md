## 1. Test scaffolding first (TDD)

- [x] 1.1 Test-source directory created at
  `judo-services-cxf-osgi/src/test/java/hu/blackbelt/judo/services/cxf/osgi/component/`.
- [x] 1.2 Confirmed parent-pom test deps auto-inherit. `judo-platform-services/pom.xml`
  declares `junit-jupiter` (line 56–60), `mockito-core` (line 104–108), and
  `mockito-junit-jupiter` (line 111–115) at test scope with versions in `<dependencies>`
  (not `<dependencyManagement>`), so child modules inherit them automatically. **Zero
  change to `judo-services-cxf-osgi/pom.xml`.**
- [x] 1.3 Wrote `AcceptLanguageCaptureInterceptorComponentTest` covering three scenarios:
  1. `activate_registersAcceptLanguageCaptureInterceptorAsCxfInterceptor` — activate on a
     mocked `ComponentContext` whose `getProperties()` returns a `Dictionary` with
     `judo.model.name=TestModel` and `interceptor.direction=in`. Assert
     `bundleContext.registerService(Interceptor.class, <AcceptLanguageCaptureInterceptor>, <props>)`
     was called exactly once with a non-null interceptor and props carrying the two
     required keys.
  2. `deactivate_unregistersService_whenPreviouslyRegistered` — after successful activate,
     `deactivate()` invokes `serviceRegistration.unregister()` exactly once.
  3. `deactivate_isNoop_whenActivateNeverCalled` — `deactivate()` never touches a null
     registration.
- [x] 1.4 RED phase confirmed: `./mvnw -pl judo-platform-services/judo-services-cxf-osgi test -DskipFeaturesValidation`
  failed with `cannot find symbol: class AcceptLanguageCaptureInterceptorComponent`
  before the implementation was written.

## 2. Implement the new component

- [x] 2.1 Created
  `judo-services-cxf-osgi/src/main/java/hu/blackbelt/judo/services/cxf/osgi/component/AcceptLanguageCaptureInterceptorComponent.java`
  mirroring `FaultInterceptorComponent`:
  - `@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)`.
  - No `@Designate`, no `@ObjectClassDefinition`.
  - Private field `ServiceRegistration serviceRegistration = null;`.
  - `@Activate public void activate(ComponentContext componentContext)`:
    1. Instantiate `new AcceptLanguageCaptureInterceptor()`.
    2. `serviceRegistration = componentContext.getBundleContext().registerService(Interceptor.class, interceptor, componentContext.getProperties());`
  - `@Deactivate public void deactivate()`:
    - `if (serviceRegistration != null) { try { serviceRegistration.unregister(); } catch (Exception ignored) {} }`.
  - EPL-2.0 license header identical to `FaultInterceptorComponent`.
- [x] 2.2 GREEN phase: `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`.
- [x] 2.3 `./mvnw -pl judo-platform-services/judo-services-cxf-osgi install -DskipFeaturesValidation`
  — `BUILD SUCCESS`. Manifest confirms `hu.blackbelt.judo.runtime.core.jaxrs.cxf.interceptors;version="[1.0,2)"`
  in `Import-Package`. SCR descriptor emitted at
  `OSGI-INF/hu.blackbelt.judo.services.cxf.osgi.component.AcceptLanguageCaptureInterceptorComponent.xml`
  with `configuration-policy="require"`, `immediate="true"`, `activate="activate"`,
  `deactivate="deactivate"` — matches the `FaultInterceptorComponent` descriptor shape
  (no declarative `<service>` block because registration is imperative).

## 3. Wire into `CxfActivator`

- [x] 3.1 Added constant (adjacent to existing PID constants):
  ```java
  public static final String ACCEPT_LANGUAGE_CAPTURE_INTERCEPTOR_PID =
          AcceptLanguageCaptureInterceptorComponent.class.getName();
  ```
- [x] 3.2 Added private method:
  ```java
  private void addAcceptLanguageCaptureInterceptor(final String modelName) {
      final Dictionary<String, Object> props = new Hashtable<>();
      props.put(CREATED_BY, this.getClass().getName());
      props.put(JUDO_MODEL_NAME, modelName);
      props.put(INTERCEPTOR_DIRECTION, INTERCEPTOR_DIRECTION_IN);
      try {
          configAdmin.createFactoryConfiguration(ACCEPT_LANGUAGE_CAPTURE_INTERCEPTOR_PID, "?")
                     .update(props);
      } catch (IOException e) {
          log.error("Invalid ASM model - Name: " + modelName, e);
      }
  }
  ```
- [x] 3.3 Called `addAcceptLanguageCaptureInterceptor(modelName)` from `install(final String modelName)`,
  placed between `addFaultInterceptor(modelName)` and `addDefaultRequestContentTypeSetter(modelName)`.
- [x] 3.4 Added the matching cleanup entry inside `removeInterceptors(final String modelName)`:
  ```java
  cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
          "(&(service.factoryPid=" + ACCEPT_LANGUAGE_CAPTURE_INTERCEPTOR_PID
                  + ")(" + JUDO_MODEL_NAME + "="
                  + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
  ```
- [x] 3.5 Rebuilt the bundle: `./mvnw -pl judo-platform-services/judo-services-cxf-osgi install -DskipFeaturesValidation`
  — green, 3 tests still pass. Full `git diff` on `CxfActivator.java`: 22 lines added,
  0 removed (1 constant, 1 install-site call, 1 new method, 1 cleanup entry).

## 4. Reactor & feature-validation builds

- [x] 4.1 `./mvnw install -DskipTests -P!verify-feature` from the platform root — `BUILD
  SUCCESS` in 3:01 min, including both offline Karaf assemblies
  (`judo-platform-karaf-offline`, `judo-platform-sdk-karaf-offline`).
- [x] 4.2 `./mvnw -pl judo-platform-karaf-features install` — `Features verified: 25,
  failures: 0, ignored: 0, skipped: 0`. `BUILD SUCCESS`.
- [x] 4.3 `./mvnw install -DskipTests` (feature validation ENABLED): `BUILD SUCCESS`
  in 4:03 min. Feature-verify tallies across the reactor: 25 + 0 + 3 + 0 = 28 features
  verified, 0 failures, 0 ignored, 0 skipped.

## 5. Live smoke test in Karaf

- [x] 5.1 Started ActionGroupTest itest app pinned at `2.0.1-SNAPSHOT` and
  `judo-runtime-core-version=1.0.6.20260728_083649_40b05598_feature_JNG_6415_MultiLanguageSupport`
  via `./judo.sh build -F start` (frontend skipped, backend Karaf on :8181/:8101).
- [x] 5.2 `service:list org.apache.cxf.interceptor.Interceptor` shows our factory config
  properties on the registered service:
  `judo.model.name = ActionGroupTest`, `interceptor.direction = in`,
  `service.factoryPid = hu.blackbelt.judo.services.cxf.osgi.component.AcceptLanguageCaptureInterceptorComponent`,
  `.__createdBy = hu.blackbelt.judo.services.cxf.osgi.CxfActivator`.
- [x] 5.3 `scr:info` reveals ACTIVE component (implicit: service registration only
  happens on `@Activate`).
- [x] 5.4 `service:list` shows the Interceptor **`Used by: CXF JAX-RS application
  manager (97)`** — CXF has retrieved our service via the `INTERCEPTORS_IN_FILTER_KEY`
  LDAP filter and composed it into the model's request bus.
- [x] 5.5 **Behavior probe verified live via `LogOperationCallInterceptor`** (activated
  the `.java.default` template, added
  `log.info("[locale-probe] RequestLocaleHolder.getAcceptLanguage() = {}", RequestLocaleHolder.getAcceptLanguage());`
  in `preCall(...)`, hot-swapped the interceptors bundle via `bundle:update 164;
  bundle:refresh 164`):

  Request 1 (`curl -H 'Accept-Language: hu-HU' -X POST ... /galaxies/~list` on Jetty
  worker `qtp1021381362-893`):
  ```
  [locale-probe] RequestLocaleHolder.getAcceptLanguage() = hu-HU
  ```

  Request 2 (same curl, no `Accept-Language`, different worker `qtp1021381362-227`):
  ```
  [locale-probe] RequestLocaleHolder.getAcceptLanguage() = null
  ```

  Both requests returned HTTP 200. The `hu-HU` outcome definitively demonstrates the
  backend observing the caller's `Accept-Language` preference through the full request
  pipeline. The `null` outcome demonstrates the interceptor's always-set semantic
  (no stale-value leak on a re-used pooled thread).

  **Cleanup:** the probe was reverted after verification by
  `mv LogOperationCallInterceptor.java LogOperationCallInterceptor.java.default` in
  the ActionGroupTest checkout; the `judo-platform` change is unaffected either way.

## 5.6 Platform integration test (`judo-platform-itest`)

- [~] 5.6.1 Attempted a hygiene run of `python3 postman-integration-test.py -m
  CRUD_Object,CRUD_Object_Operations_single` after `npm i -g newman`. Karaf startup
  failed the health check because the CRUD_Object / CRUD_Object_Operations_single
  model bundles could not resolve:
  ```
  Unable to resolve CRUD_Object: missing requirement
    osgi.wiring.package=com.fasterxml.jackson.annotation,
    version>=2.15.0, <3.0.0
  ```
  even though `jackson-annotations-2.19.2.jar` is present in the assembly's
  `.karaf/system/`. This is a Karaf feature-composition / package-export issue
  **unrelated to this change** — verified by `git diff --stat` showing our diff
  is 22 LOC on `CxfActivator.java` + 4 LOC cross-reference + 3 new files, none of
  which touch Jackson, feature descriptors, root `pom.xml`, or any version pin.

  Most likely cause: `wire-principal-locale-osgi`'s bump of
  `judo-runtime-core-version` to the JNG-6415 feature-branch tag pulled in a
  Jackson dependency uplift that the platform's `judo-platform-karaf-features`
  feature.xml doesn't export at the required version. This would also affect
  `wire-principal-locale-osgi` if that change were run through `platform-itest`
  (which its `tasks.md` §8 similarly did not do).

  **Action:** track as a pre-existing environmental bug against the parent
  JNG-6415 story, or defer to a separate cleanup ticket. Not blocking for this
  narrow OSGi-wiring change.

## 6. Documentation & housekeeping

- [x] 6.1 Cross-referenced from `wire-principal-locale-osgi/proposal.md`
  §"Explicitly out of scope": replaced informal mention with link to this change dir.
- [x] 6.2 Cross-referenced from `judo-runtime-core/docs/JNG-6415-HANDOFF.md` §9 item 1:
  points to both `wire-principal-locale-osgi` and `add-anonymous-request-locale`
  companion changes on the platform side.
- [ ] 6.3 If OpenSpec archival convention is adopted in this repo, move
  `openspec/changes/add-anonymous-request-locale/` to `openspec/changes/archive/` after
  merge.

## 7. Merge gates (process-level, not code)

- [ ] 7.1 Confirm `<judo-runtime-core-version>` in root `pom.xml` is a develop snapshot at
  merge time (must not merge while pinned at the JNG-6415 feature-branch tag). Shared
  gate with `wire-principal-locale-osgi`.
- [ ] 7.2 Commit message convention: every commit references `JNG-6415`. This change
  belongs to the same JIRA ticket as `wire-principal-locale-osgi`.
- [ ] 7.3 PR description explicitly notes the dependency on `wire-principal-locale-osgi`
  being merged first (or in the same PR train), because the value written to
  `RequestLocaleHolder` is only consumed by `PrincipalLocaleProvider` — with only this
  change and not the other, the capture would happen but no downstream reader exists.

## Implementation Status Summary (before start)

- **Runtime-core prerequisites:** `AcceptLanguageCaptureInterceptor` (73 LOC) and
  `RequestLocaleHolder` (69 LOC) both exist on
  `judo-runtime-core:feature/JNG-6415_MultiLanguageSupport@40b05598`. `AcceptLanguageCaptureInterceptorTest`
  is green there (6 tests). Zero runtime-core changes required.
- **Platform baseline:** `wire-principal-locale-osgi` is code-complete and verified live
  (see its `tasks.md` §8.3). `<judo-runtime-core-version>` already points at the correct
  feature-branch tag. `judo-services-cxf-osgi` already depends on
  `judo-runtime-core-jaxrs-cxf` (compile scope). `judo-services-cxf` feature already
  installs the bundle carrying our interceptor class.
- **Scope of this change:** 1 new source file (~40 LOC), edits to `CxfActivator.java`
  (~25 new LOC across three sites), 1 new test class (~60 LOC), 4 OpenSpec documents.
  Optional: 3 test-scope dep entries in `judo-services-cxf-osgi/pom.xml` if not inherited.
- **Estimated effort:** 2–3 hours end-to-end including reactor build and live smoke test.
