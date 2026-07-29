## Why

`judo-runtime-core` shipped a follow-up refactor on the `feature/JNG-6415_MultiLanguageSupport`
branch, `consolidate-locale-config-object`, that groups the four locale settings —
`principalLocaleAttribute`, `supportedLanguages`, `defaultLanguage`, `browserLanguageCheck` — into
one immutable value object (`hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig`,
Lombok `@Value @Builder`, memoized `getParsedSupportedLanguages()`, `isEnabled()` gate).

That refactor **removed the per-scalar builder setters** on `DefaultActorResolver.builder()` and
**changed the ctor** of `PrincipalLocaleProvider` — replacing four setters and three ctor args with
a single `.localeConfig(PrincipalLocaleConfig)` / `(context, PrincipalLocaleConfig)` surface.

`judo-platform`'s two OSGi components landed by `wire-principal-locale-osgi` — grep-verified
against the tree at HEAD:

- `judo-services-dispatcher-osgi/.../component/DefaultActorResolverComponent.java` (lines 80–89)
  calls the removed `.principalLocaleAttribute(...).supportedLanguages(...).defaultLanguage(...)
  .browserLanguageCheck(...)` chain.
- `judo-services-dispatcher-osgi/.../component/PrincipalLocaleProviderComponent.java` (lines 67–72)
  calls the removed 4-arg `new PrincipalLocaleProvider(context, attr, csv, default)` ctor.

Both will **fail to compile** the moment the platform bumps `judo-runtime-core-version` past the
refactor commit.

## What Changes

Two source files under `judo-platform-services/judo-services-dispatcher-osgi`, both mechanical
translations that build a `PrincipalLocaleConfig` from the existing `@ObjectClassDefinition Config`
values (which stay exactly as they are) and hand it to the new upstream surface.

### 1. `DefaultActorResolverComponent`

- Replace the four builder calls in `@Activate` with a single `.localeConfig(...)` that constructs
  a `PrincipalLocaleConfig` from the same four `Config` attributes.
- Import `hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig`.
- **No change** to the inner `@ObjectClassDefinition Config` interface — the four
  `@AttributeDefinition`s (`principalLocaleAttribute`, `supportedLanguages`, `defaultLanguage`,
  `browserLanguageCheck`) keep their names, types, defaults, and descriptions.

### 2. `PrincipalLocaleProviderComponent`

- Replace the 4-arg `new PrincipalLocaleProvider(context, attr, csv, default)` in `@Activate` with
  `new PrincipalLocaleProvider(context, PrincipalLocaleConfig.builder()… .build())`.
- Import `hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig`.
- **No change** to the inner `@ObjectClassDefinition Config` interface — the three
  `@AttributeDefinition`s stay as they are. This component intentionally does not expose
  `browserLanguageCheck` (per the original `wire-principal-locale-osgi` design D-omission);
  `PrincipalLocaleConfig.Builder` defaults it to `Boolean.TRUE` via `@Builder.Default`, which is
  the same default-on semantics the provider already applied.

### 3. Prerequisite: bump `judo-runtime-core-version`

- Update `<judo-runtime-core-version>` in the root `pom.xml` to a build that contains the
  `consolidate-locale-config-object` runtime-core change (i.e. any snapshot built from the
  `feature/JNG-6415_MultiLanguageSupport` branch after that refactor's commit). Existing branch
  builds published under the same timestamp+SHA convention already used by the pinned line
  (`1.0.6.<timestamp>_<sha>_feature_JNG_6415_MultiLanguageSupport`) work — pick the newest.

## Non-Goals

- **No OSGi surface change.** ConfigAdmin PIDS, `@AttributeDefinition` keys / defaults /
  descriptions, `JUDO_PLATFORM_*` env-var names, and the
  `DispatcherServiceActivator.template` all stay exactly as `wire-principal-locale-osgi` left
  them. Operators do not need to reconfigure anything.
- **No `DispatcherServiceActivator.PIDS` change.** The four keys (`principalLocaleAttribute`,
  `supportedLanguages`, `defaultLanguage`, `browserLanguageCheck` on `DefaultActorResolverComponent`
  and the three keys on `PrincipalLocaleProviderComponent`) are still populated on the OSGi side
  before being handed to the components.
- **No pom-dependency change.** `PrincipalLocaleConfig` reaches
  `judo-services-dispatcher-osgi` transitively through the existing
  `judo-runtime-core-dispatcher` → `judo-runtime-core-security` chain (verified in the runtime-core
  poms). The bnd plugin will auto-add `hu.blackbelt.judo.runtime.core.security` to the bundle's
  `Import-Package` when it sees the new reference.
- **No spec / semantics change.** Every scenario in `principal-locale-osgi-wiring` — activation
  with all four values, activation with defaults, `LocaleProvider` registration and pickup by
  `I18nServiceImpl` — resolves identically to today.

## Capabilities

### New Capabilities
_None._

### Modified Capabilities
- `principal-locale-osgi-wiring` — clarifies that the two OSGi components internally build a
  `PrincipalLocaleConfig` value object and hand it to the upstream `DefaultActorResolver.builder()`
  / `PrincipalLocaleProvider` ctor. OSGi surface, config keys, defaults, and every observable
  behaviour are unchanged.

## Impact

- **judo-services-dispatcher-osgi**: two source files touched (~10 lines each), one new import in
  each. Bundle's `Import-Package` gains `hu.blackbelt.judo.runtime.core.security` automatically.
- **Root `pom.xml`**: `<judo-runtime-core-version>` bumped to a snapshot that contains the
  runtime-core `consolidate-locale-config-object` refactor.
- **Config templates, PIDS, karaf `cfg` files, env vars**: unchanged.
- **Backwards compatibility (deployments)**: seamless — a running Karaf instance sees the same
  four config keys with the same defaults and the same runtime behaviour after the bundle upgrade.
- **Backwards compatibility (source consumers of the two components)**: none in the tree; the
  components are activated by SCR and not imported elsewhere in the platform (verified by grep for
  `DefaultActorResolverComponent`/`PrincipalLocaleProviderComponent` outside their own files).
