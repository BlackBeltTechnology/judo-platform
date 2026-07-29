## Why

`judo-runtime-core` PR `feature/JNG-6415_MultiLanguageSupport` shipped the runtime for principal
locale resolution: `PrincipalLocaleResolver`, `PrincipalLocaleProvider`, and four `JUDO_PLATFORM_*`
parameters wired into `DefaultActorResolver` via Guice and Spring. The proposal
`add-principal-locale-resolution` explicitly deferred the platform layer:

> judo-platform OSGi wiring (`@AttributeDefinition` + PIDS mapping the `JUDO_PLATFORM_*` env vars,
> plus the `PrincipalLocaleProvider` OSGi `@Component` service registration) is a follow-up.

Without that wiring, Karaf deployments cannot enable the feature — env vars never reach
`DefaultActorResolver`, and `I18nServiceImpl`'s optional `@Reference LocaleProvider` stays unbound,
so backend messages continue to fall back to `defaultLocale` regardless of the authenticated user.

The goal for this change is narrow and concrete: **when an authenticated user's OIDC token carries a
`locale` claim, backend message bundles served through `hu.blackbelt.osgi.i18n` SHALL resolve in
that locale.** No model change, no browser-header handling on the platform side, no anonymous-request
path (the anonymous capability is a separate deferred concern, see
`add-anonymous-request-locale`).

## What Changes

Two OSGi components in `judo-platform-services`, plus their activator and config-template updates.
Mirrors the `add-acceptable-clients-whitelist` (#363) pattern exactly.

### 1. Extend `DefaultActorResolverComponent` (dispatcher-osgi)

- Add four `@AttributeDefinition`s to the inner `Config` interface: `principalLocaleAttribute`
  (default `""` — blank keeps the feature OFF), `supportedLanguages`, `defaultLanguage`
  (default `"en-US"`), `browserLanguageCheck` (default `false`).
- `principalLocaleAttribute` MUST be exposed (revised from an earlier draft that hid it): the same
  attribute name gates both the stored-locale tier and the OIDC-token-claim tier inside
  `PrincipalLocaleProvider`. Hiding it made the entire feature dormant in the runtime. Default `""`
  preserves backward compatibility — all tiers remain OFF unless the deployment sets the env var
  (`JUDO_PLATFORM_PRINCIPAL_LOCALE_ATTRIBUTE=locale` for standard OIDC).
- Thread all four attrs into `DefaultActorResolver.builder()` (Lombok `@Builder` already exposes
  these setters — verified against runtime-core sources).
- Update `DispatcherServiceActivator` PIDS map so ConfigAdmin propagates the three keys to the
  component.
- Update `hu.blackbelt.judo.services.dispatcher.osgi.DispatcherServiceActivator.template` with the
  three `${…!""}` lines so the config set generator can substitute environment values.

### 2. Add `PrincipalLocaleProviderComponent` (dispatcher-osgi)

- New OSGi component registering `hu.blackbelt.judo.runtime.core.dispatcher.environment.PrincipalLocaleProvider`
  as a `hu.blackbelt.osgi.i18n.api.LocaleProvider` service.
- `I18nServiceImpl` picks it up via its optional `@Reference LocaleProvider` (verified: STATIC,
  OPTIONAL cardinality, no competing service). Existing `defaultLocale` fallback preserved when the
  provider returns `Optional.empty()`.
- Takes three config attrs (`principalLocaleAttribute`, `supportedLanguages`, `defaultLanguage`)
  and the runtime-core `Context` `@Reference` already tracked by dispatcher-osgi. Provider
  constructor signature is
  `(Context, String principalLocaleAttribute, String supportedLanguages, String defaultLanguage)`
  (verified against
  `judo-runtime-core-dispatcher/.../environment/PrincipalLocaleProvider.java:65`).
  `browserLanguageCheck` is **not** a parameter of this provider and belongs only on
  `DefaultActorResolverComponent`.
- Update `DispatcherServiceActivator` PIDS + config template symmetrically.

### 3. Add `osgi-i18n` bundles to Karaf assembly

- `judo-platform-karaf-features/src/main/feature/feature.xml` currently ships **no** `osgi-i18n`
  bundles — verified via `grep -r i18n judo-platform-karaf-features/` (zero matches). Without the
  impl (`i18n-resourcebundle`) in the assembly, there is no `I18nServiceImpl` in the runtime to
  bind to the `LocaleProvider` we register, and the end-to-end goal is unreachable.
- Add `mvn:hu.blackbelt.osgi.i18n/i18n-api/${osgi-i18n-version}` and
  `mvn:hu.blackbelt.osgi.i18n/i18n-impl/${osgi-i18n-version}` as `<bundle>` entries in the
  platform feature. Introduce `<osgi-i18n-version>` property in the root `pom.xml`.
  **Note on artifactId:** the module lives under directory `i18n-resourcebundle/` but its Maven
  `artifactId` is `i18n-impl` (verified in `osgi-i18n/i18n-resourcebundle/pom.xml`). Use `i18n-impl`
  in the feature descriptor.
  **Version pin:** `1.1.0-SNAPSHOT` from the local `osgi-i18n` checkout — the timestamped
  `1.1.0.20250606_064429_c67d97cd_develop` version has `i18n-api` on Nexus but not `i18n-impl`
  (likely a build/rename crossover). Re-pin to a real develop snapshot before merging.
- Run Karaf feature validation to confirm resolvability.

### Explicitly out of scope for this change

- `KeycloakLoginInterceptorComponent` browser-tier config knob (only affects browser-Accept-Language
  tier, which we're leaving OFF; the runtime default `true` is harmless when
  `principalLocaleAttribute` is unset because header capture only happens when the gate is on AND
  the feature has an attribute to persist to).
- `AcceptLanguageCaptureInterceptorComponent` in cxf-osgi (anonymous request path). Delivered by
  the companion change [`add-anonymous-request-locale`](../add-anonymous-request-locale/proposal.md),
  same JIRA ticket (JNG-6415).
- Stored-locale DAO write path — requires `IdentifierProvider @Reference` and a model with a mapped
  `locale` attribute. Out of scope; can be added later without breaking anything wired here.
- Frontend `i18n-provider` changes — live in a different repo and are covered by a companion change
  or ticket (see Impact below).
- Model-level i18n authoring surface (ESM/JSL DSL for messages + tatami generator emitting
  `_<lang>.properties`) — separate epic.

## Capabilities

### New Capabilities

- `principal-locale-osgi-wiring`: OSGi/ConfigAdmin wiring that propagates the
  `JUDO_PLATFORM_SUPPORTED_LANGUAGES`, `JUDO_PLATFORM_DEFAULT_LANGUAGE`, and
  `JUDO_PLATFORM_BROWSER_LANGUAGE_CHECK` environment values into
  `DefaultActorResolverComponent` and the newly-registered `PrincipalLocaleProviderComponent`, so
  `hu.blackbelt.osgi.i18n.api.LocaleProvider` becomes bound in Karaf deployments and the resolved
  BCP-47 locale drives `I18nServiceImpl` message lookups.

### Modified Capabilities

- `dispatcher` — `DefaultActorResolverComponent` gains three configuration attributes and a new
  sibling component registering a `LocaleProvider` service.

## Impact

- **judo-platform-services / judo-services-dispatcher-osgi**: two source files touched
  (`DefaultActorResolverComponent`, `DispatcherServiceActivator`), one new file
  (`PrincipalLocaleProviderComponent`). New Maven `compile` dependency on
  `hu.blackbelt.osgi.i18n:i18n-api`. The `hu.blackbelt.judo.runtime.core.dispatcher.environment`
  package is already re-exported by `judo-runtime-core-dispatcher` (verified
  `Export-Package>hu.blackbelt.judo.runtime.core.dispatcher.*` in its pom) — no runtime-core
  packaging change required.
- **judo-platform-config-templates**: one file touched
  (`DispatcherServiceActivator.template`) — three lines added.
- **judo-platform-karaf-features**: `src/main/feature/feature.xml` gains two `<bundle>` entries
  (`i18n-api`, `i18n-resourcebundle`). New `<osgi-i18n-version>` property in root `pom.xml`.
- **Backward compatible**: all three new attributes have safe defaults
  (`supportedLanguages=""`, `defaultLanguage="en-US"`, `browserLanguageCheck=false`). With defaults,
  the resolver collapses to "always return `en-US`" — identical to today's behaviour except that
  `LocaleProvider` is now bound and `I18nServiceImpl` will return the resolved value instead of
  falling back to `defaultLocale` from its own config. Verify that `defaultLocale` on
  `I18nServiceImpl` config does not need to change (it will simply be shadowed by our provider when
  present).
- **Runtime dependency version**: bumps `<judo-runtime-core-version>` from
  `1.0.6.20260313_043729_714cf828_develop` to the JNG-6415 feature-branch build
  `1.0.6.20260728_083649_40b05598_feature_JNG_6415_MultiLanguageSupport` for development. **This
  platform PR must not merge to `develop` while pinned at a feature-branch runtime-core**: once
  runtime-core JNG-6415 merges to its own `develop` and a new develop snapshot is published,
  re-pin the platform to that develop snapshot before merging.
- **Companion follow-ups (not in this change)**:
  1. Frontend `i18n-provider` — read `locale` claim from the auth token before falling back to
     `localStorage`/default, so the UI language matches the resolved backend locale for the same
     authenticated user.
  2. Hand-authored demo scaffolding in a throwaway model (`DemoMessages.java` interface +
     `DemoMessages.properties` + `DemoMessages_hu.properties` + a custom operation invoking
     `demoMessages.greeting(...)` + a bundle-activator `I18nServiceImpl.register(...)` call) so a
     human can see the message flip end-to-end. Not part of this platform-wiring change.
  3. Keycloak realm mapper configuration adding the `locale` OIDC claim from the user profile
     (Keycloak ships this mapper by default under name "locale" — verify per deployment).
