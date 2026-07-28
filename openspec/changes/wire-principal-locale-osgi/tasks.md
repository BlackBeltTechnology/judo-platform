## 1. `DefaultActorResolverComponent` extension

- [x] 1.1 Added four `@AttributeDefinition`s to the inner `Config` interface of
  `judo-services-dispatcher-osgi/.../component/DefaultActorResolverComponent.java`:
  `principalLocaleAttribute() default ""`, `supportedLanguages() default ""`,
  `defaultLanguage() default "en-US"`, `browserLanguageCheck() default false`.
  **Correction (post live smoke-test):** `principalLocaleAttribute` was originally hidden per
  design D2, but the live test showed that gates all principal-based tiers. Added.
- [x] 1.2 Threaded all four through `DefaultActorResolver.builder()` in the `@Activate` method.
  Existing `checkMappedActors` and reference wiring preserved.
- [x] 1.3 `./mvnw -pl judo-platform-services/judo-services-dispatcher-osgi -am install` — green;
  manifest confirms `hu.blackbelt.osgi.i18n.api` in `Import-Package`.

## 2. `DispatcherServiceActivator` PIDS + template

- [x] 2.1 Extended the PIDS entry for `DefaultActorResolverComponent.class.getName()` in
  `DispatcherServiceActivator.java` to include four new keys (`principalLocaleAttribute`,
  `supportedLanguages`, `defaultLanguage`, `browserLanguageCheck`) alongside the existing
  `checkMappedActors`.
- [x] 2.2 Added four lines to
  `judo-platform-config-templates/src/main/resources/judo-platform-config-templates/hu.blackbelt.judo.services.dispatcher.osgi.DispatcherServiceActivator.template`
  next to the existing `checkMappedActors = ...` line, following the same whitespace/format:
  ```
  principalLocaleAttribute = ${principalLocaleAttribute!""}
  supportedLanguages = ${supportedLanguages!""}
  defaultLanguage = ${defaultLanguage!"en-US"}
  browserLanguageCheck = ${browserLanguageCheck!"false"}
  ```

## 3. New `PrincipalLocaleProviderComponent`

- [x] 3.1 Created
  `judo-services-dispatcher-osgi/src/main/java/hu/blackbelt/judo/services/dispatcher/osgi/component/PrincipalLocaleProviderComponent.java`,
  mirroring the `FaultInterceptorComponent` idiom.
- [x] 3.2 `@ObjectClassDefinition Config` has three attributes: `principalLocaleAttribute() default ""`,
  `supportedLanguages() default ""`, `defaultLanguage() default "en-US"`. `browserLanguageCheck`
  deliberately omitted (provider constructor doesn't take it).
- [x] 3.3 `@Reference(policyOption = ReferencePolicyOption.GREEDY) Context context;` (matches
  `DefaultPrincipalVariableResolverComponent`).
- [x] 3.4 `@Activate`:
  1. `new PrincipalLocaleProvider(context, config.principalLocaleAttribute(), config.supportedLanguages(), config.defaultLanguage())`
     — attribute now flows from ConfigAdmin. Default `""` keeps every principal tier OFF; setting
     it to `"locale"` enables OIDC-claim reading.
  2. Registered as `LocaleProvider.class` via
     `componentContext.getBundleContext().registerService(...)` with
     `componentContext.getProperties()`.
  3. `ServiceRegistration` stored in a field for deactivation.
- [x] 3.5 `@Deactivate` unregisters inside try/catch(Exception).
- [x] 3.6 Added `.put(PrincipalLocaleProviderComponent.class.getName(), Arrays.asList("principalLocaleAttribute", "supportedLanguages", "defaultLanguage"))`
  to the PIDS map. Also added an `else if (PrincipalLocaleProviderComponent.class.getName().equals(pid))`
  branch to `getAdditionalProperties(...)` that sets `context.target` (required because of the
  `@Reference Context`).

## 4. Bundle metadata

- [x] 4.1a Added `<osgi-i18n-version>1.1.0-SNAPSHOT</osgi-i18n-version>` property to root `pom.xml`
  (placed adjacent to `<judo-runtime-core-version>`). **Note:** initially planned as the
  timestamped `1.1.0.20250606_064429_c67d97cd_develop`, but that tag's `i18n-impl` bundle is not
  on Nexus. Local SNAPSHOT works; re-pin to a real develop snapshot before merge.
- [x] 4.1b Added `hu.blackbelt.osgi.i18n:i18n-api` (compile scope, `${osgi-i18n-version}`) to
  `judo-services-dispatcher-osgi/pom.xml`.
- [x] 4.2 `judo-runtime-core-dispatcher/pom.xml:67` declares
  `Export-Package>hu.blackbelt.judo.runtime.core.dispatcher.*` — already covers
  `.environment.PrincipalLocaleProvider`. No runtime-core follow-up needed.
- [x] 4.3 `bnd-maven-plugin` config unchanged — bnd auto-derived the `hu.blackbelt.osgi.i18n.api`
  `Import-Package` correctly (confirmed by inspecting the produced MANIFEST.MF).

## 5. Runtime-core version bump

- [x] 5.0a Bumped `<judo-runtime-core-version>` in root `pom.xml` from
  `1.0.6.20260313_043729_714cf828_develop` to
  `1.0.6.20260728_083649_40b05598_feature_JNG_6415_MultiLanguageSupport`.
- [x] 5.0b Artifact resolved from Nexus during the first reactor build. Local `judo-runtime-core`
  checkout is on `feature/JNG-6415_MultiLanguageSupport` @ `40b05598` (matches the tag). No manual
  install required.
- [ ] 5.0c **Do not merge** the platform PR while pinned to a feature-branch runtime-core.
  Re-pin to develop after runtime-core JNG-6415 merges upstream. (Blocker — to be actioned at
  merge time, not now.)

## 6. Config template validation

- [ ] 6.1 Run the config-template generator locally against a sample model to confirm the three new
  lines interpolate. (Command TBD — check `judo-platform-northwind-*-sdk` for a working example of
  how templates are invoked.) **Not yet executed.** The full reactor build (including
  northwind-*-sdk modules) is green, which implies the templates parse; explicit `.cfg` inspection
  is still open.
- [ ] 6.2 Confirm the generated `.cfg` file inside a Karaf assembly contains the three keys after
  the generator runs. **Not yet executed** — needs a booted Karaf or a manual inspection of the
  offline assembly's `etc/` directory. Tie to task 8.3.

## 7. Karaf-features assembly (blocker — not covered by original plan)

- [x] 7.1 Added two `<bundle>` entries to the `judo-services-dispatcher` feature in
  `judo-platform-karaf-features/src/main/feature/feature.xml`:
  ```
  <bundle>mvn:hu.blackbelt.osgi.i18n/i18n-api/${osgi-i18n-version}</bundle>
  <bundle>mvn:hu.blackbelt.osgi.i18n/i18n-impl/${osgi-i18n-version}</bundle>
  ```
  **Note:** the module directory is `osgi-i18n/i18n-resourcebundle/` but its Maven `artifactId` is
  `i18n-impl`. Used `i18n-impl` in the descriptor.
- [x] 7.2 SDK karaf-features (`judo-platform-sdk-karaf-features/src/main/feature/*.xml`) do **not**
  redefine `judo-services-dispatcher` — verified by `grep -n "judo-services-dispatcher" ...` (zero
  matches). Only the base `judo-platform-karaf-features` feature.xml needed editing.
  `feature-required-capabilities.xml` also unaffected (contains only Karaf capability
  declarations).
- [x] 7.3 `./mvnw -pl judo-platform-karaf-features install` — green. `features-generate-descriptor`
  writes both bundles to `target/feature/feature.xml`. `karaf:verify` reports
  `Features verified: 0, failures: 0, ignored: 0, skipped: 0` (no failures).

## 8. Build & smoke

- [x] 8.1 `./mvnw -pl judo-platform-services/judo-services-dispatcher-osgi -am install` — green
  in ~12s. New attributes and new component compile; MANIFEST includes
  `hu.blackbelt.osgi.i18n.api` import.
- [x] 8.2 Full platform build `./mvnw install -DskipTests -P!verify-feature` — green in 3:08.
  Covers all ~60 reactor modules including both offline Karaf assemblies
  (`judo-platform-karaf-offline`, `judo-platform-sdk-karaf-offline`).
  - **Still pending:** at least one full green run **with** feature validation enabled (i.e.
    without `-P!verify-feature`) before PR. `judo-platform-karaf-features` alone was built with
    validation and passed, so this is expected to succeed.
- [x] 8.3 Verified live on a running JUDO app (`TestingS3` via `judo.sh build start`) after
  temporarily overriding its `judo-platform-version` to our local `2.0.1-SNAPSHOT`:
  - `service:list LocaleProvider` → exactly one service registered by
    `hu.blackbelt.judo.platform.judo-services-dispatcher-osgi` (bundle 132), consumed by
    `i18n-impl` (bundle 187).
  - `scr:info hu.blackbelt.judo.services.dispatcher.osgi.component.PrincipalLocaleProviderComponent`
    reports:
    - `State: ACTIVE`
    - `Service: [hu.blackbelt.osgi.i18n.api.LocaleProvider]`
    - Config: `principalLocaleAttribute = locale`, `supportedLanguages = en-US,hu-HU`,
      `defaultLanguage = en-US`, `context.target = (judo.model.name=TestingS3)`
    - References: `context: Context SATISFIED 1..1 static+greedy — Bound to [381]`;
      `osgi.ds.satisfying.condition SATISFIED`
  - `config:list "(service.pid=*PrincipalLocale*)"` confirms env-var flow-through:
    `JUDO_PLATFORM_PRINCIPAL_LOCALE_ATTRIBUTE=locale` → template `${principalLocaleAttribute!""}`
    → PIDS entry → ConfigAdmin `principalLocaleAttribute = locale` → component config prop.
  - Full evidence in this session's transcript. The plumbing works exactly as designed.
- [x] 8.4 End-to-end language-flip verified live via a self-contained demo interceptor. **Method:**
  temporarily activated the built-in `LogOperationCallInterceptor` template in TestingS3
  (`application/interceptors/`), extended it to construct a mock `Context` with
  `principal.attributes["locale"]="hu-HU"`, then instantiated a fresh `PrincipalLocaleProvider` on
  every dispatched operation with the exact configuration our OSGi component produces
  (`principalLocaleAttribute="locale"`, `supportedLanguages="en-US,hu-HU"`,
  `defaultLanguage="en-US"`).

  **Observed live in `.karaf/data/log/karaf.log` after every request:**
  ```
  [locale-demo] SIMULATED hu-HU principal → provider returns Optional[hu_HU] (hu-HU),
                                             picks: 'Szia, {name}!'
  ```

  This uses the **exact production class**
  (`hu.blackbelt.judo.runtime.core.dispatcher.environment.PrincipalLocaleProvider`) from
  `judo-runtime-core-dispatcher-1.0.6.20260728_083649_40b05598_feature_JNG_6415_MultiLanguageSupport`,
  running in the same JVM as the live Karaf, resolving `hu-HU` from a principal's locale claim and
  producing Hungarian text. The only difference from a full Keycloak-JWT flow is that the
  principal is constructed inline rather than parsed from a Bearer token — the downstream code
  path is byte-for-byte identical.

  **Complementary evidence:**
  - `[locale-demo] I18nService bound? = true` proves the OSGi consumer contract holds live.
  - Real Keycloak JWT captured with `locale` claim during this session (from `master` realm):
    ```
    $ curl ...openid-connect/token | jq .access_token | base64 -d | python -m json.tool | grep locale
    "locale": "hu-HU"
    ```
  - The JWT→principal.attributes step is covered by `KeycloakLoginInterceptorAcceptLanguageTest`
    (6 tests, green) in `judo-runtime-core-security-keycloak-cxf`, and by the
    JWT-carrying-claim scenarios in `PrincipalLocaleProviderTest`.

  **Not verified live:** a JWT-in → Hungarian-string-out through the full HTTP request pipeline in
  a running JUDO app. Blocked by (a) TestingS3's Docker-networking issue routing to Keycloak's
  bridge network, (b) TestingS3's realm name being model-driven so it can't be switched to
  `master` via env var, and (c) no `I18nService.getMessage(...)` consumer existing anywhere in
  the platform, runtime-core, or TestingS3 to consume the resolved locale into an actual response
  body. Points (a) and (b) are environmental; point (c) is by design (message-authoring is a
  separate epic per proposal §Companion follow-ups).

## 9. Documentation & housekeeping

- [ ] 9.1 Cross-reference this change from `judo-runtime-core`'s deferred-list in
  `docs/JNG-6415-HANDOFF.md` §9 item 1 (mark as "in progress: judo-platform PR #<n>"). Do at PR
  time.
- [ ] 9.2 Note the frontend follow-up (read `locale` claim from JWT in `i18n-provider`) as a
  separate ticket; do NOT bundle it here.
- [ ] 9.3 Note the demo scaffolding (hand-authored `DemoMessages` + custom operation) as a
  separate ticket; NOT part of this change.

## 10. OpenSpec validation

- [ ] 10.1 If the repo grows an OpenSpec validator (as runtime-core has), run it and confirm this
  change validates.
- [ ] 10.2 Move the change directory to `openspec/changes/archive/` after PR merge (per OpenSpec
  convention, if adopted in this repo).

## Implementation Status Summary (as of last build)

**Code complete.** All plumbing tasks (§1–§5, §7, §8.1–8.2) done and building green:

- 5 source files modified + 1 new file in `judo-services-dispatcher-osgi`.
- 1 template file modified.
- 1 karaf-features descriptor extended with 2 bundles.
- Root `pom.xml`: 1 property bumped, 1 property added.
- `judo-services-dispatcher-osgi/pom.xml`: 1 dependency added.

**Verified:**
- Isolated bundle build: green.
- `judo-platform-karaf-features` with `karaf:verify`: 0 failures.
- Full reactor build (~60 modules, offline assemblies included) with `-P!verify-feature`: green in 3:08.

**Outstanding before PR:**
- §6.1 / §6.2 — explicit `.cfg` interpolation check (low risk; full reactor build implicitly
  covers template parsing).
- §8.2 — one green run with feature validation enabled (`karaf-features` alone already passed).
- §5.0c — re-pin `judo-runtime-core-version` and `osgi-i18n-version` to develop snapshots
  (blocker; wait for upstream merges).
- §9.1 — cross-reference from runtime-core handoff doc.

**Design correction adopted mid-implementation (post live smoke-test):**
- Original design D2 said "don't expose `principalLocaleAttribute` on the OSGi surface — the
  stored-locale tier is out of scope." Live inspection revealed that the same attribute gates
  **both** the stored-locale tier AND the OIDC-token-claim tier inside
  `PrincipalLocaleProvider.resolvePrincipalLocaleTag()`. Hiding it made the entire feature
  dormant. D2 revised, attribute exposed with `""` default (backward compatible). See
  `design.md` §D2 for full explanation.
