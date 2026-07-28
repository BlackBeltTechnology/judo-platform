## Context

Three facts verified against the live tree drive the design:

1. **The wiring pattern is proven.** `add-acceptable-clients-whitelist` (#363) shipped the exact
   same 5-layer flow for another `JUDO_PLATFORM_*` parameter:
   env → OSGi `@AttributeDefinition` on the component → PIDS entry in the service activator →
   config template line → constructor thread into the runtime builder. We copy this verbatim.
2. **`I18nServiceImpl` is already waiting for us.** Its `LocaleProvider @Reference` is
   `cardinality = OPTIONAL`, STATIC (see
   `/home/balazs/judo-ng/runtime/osgi-i18n/i18n-resourcebundle/src/main/java/hu/blackbelt/osgi/i18n/resourcebundle/I18nServiceImpl.java:41`).
   No competing implementation exists in the ecosystem. Registering
   `PrincipalLocaleProvider` as a `LocaleProvider` service is sufficient and requires no
   ranking/replacement games. Its `localeSupplier` already handles the `Optional.empty()` case by
   falling back to the component's own `defaultLocale`, so the transition is safe.
3. **Runtime-core already exposes what we need.**
   - `DefaultActorResolver.builder()` accepts `checkMappedActors`, `principalLocaleAttribute`,
     `supportedLanguages`, `defaultLanguage`, `browserLanguageCheck` — verified in
     `judo-runtime-core-dispatcher/.../DefaultActorResolver.java:71-95`. Lombok `@Builder` allows
     omitting any setter; we call three of the four new ones and leave `principalLocaleAttribute`
     unset so the stored-locale refresh path stays OFF (see D2).
   - `PrincipalLocaleProvider` is instantiable with
     `(Context, String principalLocaleAttribute, String supportedLanguages, String defaultLanguage)`
     — verified in
     `judo-runtime-core-dispatcher/.../environment/PrincipalLocaleProvider.java:65`. Note the
     constructor does **not** take `browserLanguageCheck`; that flag lives only on the resolver.
     `PrincipalLocaleProviderComponent` will pass `""` for `principalLocaleAttribute` (feature gate
     OFF; provider's `resolvePrincipalLocaleTag` returns `null` on blank, falling through to the
     `defaultLanguage` path).
   - `hu.blackbelt.judo.runtime.core.dispatcher.environment` is exported by runtime-core-dispatcher
     (`Export-Package>hu.blackbelt.judo.runtime.core.dispatcher.*` in its pom) — no runtime-core
     packaging change needed.
   - Runtime-core version pin for development:
     `1.0.6.20260728_083649_40b05598_feature_JNG_6415_MultiLanguageSupport` (feature-branch build).
     Re-target to a develop snapshot before this platform PR merges.

## Goals / Non-Goals

**Goals:**
- Karaf-deployed applications resolve the authenticated user's BCP-47 locale from the OIDC `locale`
  claim (via `JudoPrincipal.attributes`), filter it against `JUDO_PLATFORM_SUPPORTED_LANGUAGES`, and
  return message-bundle content in that locale through `I18nServiceImpl`.
- Existing deployments — those that do not set the new env vars — behave identically to today.
- The wiring is symmetric with acceptable-clients: same file locations, same style, same shape of
  PIDS entries, so reviewers already trained on #363 can grok it in one pass.

**Non-Goals:**
- No handling of the browser `Accept-Language` header tier in this change. The runtime supports it,
  but wiring the header-capture side (`AcceptLanguageCaptureInterceptorComponent` in cxf-osgi and
  `browserLanguageCheck` in `KeycloakLoginInterceptorComponent`) is deferred. Default is `false`
  here to keep the surface small.
- No stored-locale DAO refresh in this change. That path needs an `IdentifierProvider @Reference`
  and a model attribute; add both when the model side is ready.
- No frontend changes; no model changes; no Keycloak schema/mapper changes.

## Decisions

### D1: Register `PrincipalLocaleProvider` from dispatcher-osgi, not a new bundle

**Decision:** the new `PrincipalLocaleProviderComponent` lives in `judo-services-dispatcher-osgi`.

**Rationale:** the provider depends on runtime-core's `Context` singleton, which dispatcher-osgi
already tracks (see `DefaultContextComponent`). Any other bundle would need to duplicate that
tracking. Locality also groups the provider's config attributes with the resolver component that
consumes the same values from the same PIDS entries.

### D2 (REVISED after live smoke-test): Expose `principalLocaleAttribute`; default `""` keeps feature OFF

**Original decision:** hide `principalLocaleAttribute` from the OSGi surface, pass `""` to both
components. Rationale claimed only the stored-locale tier was gated by this attribute.

**Why revised:** live inspection of `PrincipalLocaleProvider.resolvePrincipalLocaleTag()` after the
first deployment showed the attribute gates **both** tiers of principal-based resolution — the
stored actor payload lookup **and** the OIDC token-claim lookup (`principal.getAttributes()
.get(principalLocaleAttribute)`). With the attribute blank, `resolvePrincipalLocaleTag()` returns
`null` at the guard clause, `getLocale()` falls through to `defaultLanguage`, and **every user gets
`en-US` regardless of their token**. The proposal's stated goal ("OIDC `locale` claim resolves to
Hungarian messages for Hungarian users") is unreachable in that state. Verified live in a TestingS3
deployment via `service:list LocaleProvider` — the provider was bound with `principalLocaleAttribute
= “”` but effectively inert.

**Revised decision:** expose `principalLocaleAttribute` as an `@AttributeDefinition` on **both**
`DefaultActorResolverComponent` and `PrincipalLocaleProviderComponent`. Default `""` keeps the
feature OFF (backward compatible: existing deployments see no behaviour change). Setting the env
var `JUDO_PLATFORM_PRINCIPAL_LOCALE_ATTRIBUTE=locale` (or any other claim name) enables OIDC-claim
reading.

**Storage-tier safety without a mapped-attribute prerequisite:** `DefaultActorResolver`'s DAO
refresh path is doubly gated — first by the same blank check, and second by
`asmUtils.getMappedAttributes(actorType).stream().filter(a -> a.getName().equals(principalLocaleAttribute)).findFirst()`
returning empty when the model has no such attribute. Setting the attribute is therefore safe even
on models that don't have a `locale` field.

### D3: `defaultLanguage` default value in this component

**Decision:** the OSGi `@AttributeDefinition` default is `"en-US"`. If the user unsets the env var,
the runtime resolver receives `"en-US"` — identical to the runtime-core default.

**Rationale:** OSGi Metatype defaults are propagated when no ConfigAdmin override exists. Matching
the runtime's default avoids configuration drift between Guice/Spring and OSGi deployments.

### D4: `browserLanguageCheck` default is `false` here, `true` in runtime-core

**Decision:** the OSGi default is `false` (browser tier off), overriding the runtime default `true`.
Applies **only** to `DefaultActorResolverComponent`; `PrincipalLocaleProviderComponent` does not
have this attribute (its underlying provider constructor doesn't accept it).

**Rationale:** without the header-capture interceptor wired in cxf-osgi (deferred), the browser
tier has no input anyway — the resolver would always find the header absent and fall through. `false`
makes that explicit and prevents a future half-wired state where the resolver looks for a header no
component captures. When we later add the capture interceptor, we flip this default.

### D5: `PrincipalLocaleProviderComponent` — no `serviceRegistration` field lifecycle

Follow `FaultInterceptorComponent`'s exact idiom (verified in
`/home/balazs/judo-ng/runtime/judo-platform/judo-platform-services/judo-services-cxf-osgi/src/main/java/hu/blackbelt/judo/services/cxf/osgi/component/FaultInterceptorComponent.java`):
`ServiceRegistration serviceRegistration = null;` field; `@Activate` sets it via
`componentContext.getBundleContext().registerService(LocaleProvider.class, provider, componentContext.getProperties())`;
`@Deactivate` unregisters inside try/catch.

### D6: Ship `osgi-i18n` bundles in the Karaf assembly

**Decision:** add both `mvn:hu.blackbelt.osgi.i18n/i18n-api/${osgi-i18n-version}` and
`mvn:hu.blackbelt.osgi.i18n/i18n-impl/${osgi-i18n-version}` (note: real artifactId is `i18n-impl`,
despite the module directory being named `i18n-resourcebundle/`) to
`judo-platform-karaf-features/src/main/feature/feature.xml`. Introduce `<osgi-i18n-version>` in the
root `pom.xml`.

**Rationale:** grepping the current karaf-features tree (`grep -rn i18n
judo-platform-karaf-features/`) returned zero matches. `I18nServiceImpl` — the sole consumer of
`LocaleProvider` — is not deployed by the stock JUDO Karaf assembly today. Registering the
provider without shipping the impl would satisfy §1 of the acceptance criteria ("service is
registered") but leave §4 ("end-to-end locale resolution") unverifiable in a stock boot. Both
bundles are needed. `i18n-resourcebundle` transitively requires `i18n-api`, so declaration order
doesn't matter, but list both explicitly for clarity.

**Version pin (as implemented):** `1.1.0-SNAPSHOT`. The timestamped tag
`1.1.0.20250606_064429_c67d97cd_develop` has `i18n-api` on Nexus but not `i18n-impl` — the impl
bundle at that timestamp appears to have been renamed / never published under the current
artifactId, so no fetchable jar exists. Local `mvn install` of `/home/balazs/judo-ng/runtime/osgi-i18n`
provides `1.1.0-SNAPSHOT` locally; a downstream develop snapshot will replace it before merge.
`LocaleProvider` API confirmed: `Optional<Locale> getLocale()` in
`/home/balazs/judo-ng/runtime/osgi-i18n/i18n-api/src/main/java/hu/blackbelt/osgi/i18n/api/LocaleProvider.java`.

## Risks / Trade-offs

- **Runtime-core version pin.** This change depends on `judo-runtime-core` at a version that
  contains JNG-6415 — currently the feature-branch build
  `1.0.6.20260728_083649_40b05598_feature_JNG_6415_MultiLanguageSupport` (commit `40b05598` on
  `feature/JNG-6415_MultiLanguageSupport`, verified via `git log -1` in the local checkout).
  Mitigation: keep the platform branch open until runtime-core lands on `develop`; then re-target
  the version property to the develop snapshot before merging.
- **`I18nServiceImpl` STATIC cardinality.** If `PrincipalLocaleProviderComponent` registers *after*
  `I18nServiceImpl` activates, SCR will not rebind. Both components use `immediate = true`, and OSGi
  DS handles ordering deterministically from service dependencies — but there is no explicit
  ordering guarantee. Mitigation: if we observe non-binding in practice, switch
  `I18nServiceImpl.@Reference LocaleProvider` to `ReferencePolicy.DYNAMIC` (one-line change in the
  osgi-i18n repo, non-breaking).
- **Config-template values as strings.** `browserLanguageCheck` is a boolean in OSGi metatype but
  arrives from the env as a string. Verify the configset generator coerces `"true"`/`"false"`
  correctly — the existing `checkMappedActors` boolean already goes through this path successfully
  (see the existing entry in `DispatcherServiceActivator`).

## Migration Plan

- Existing deployments that set none of the new env vars: no observable change beyond
  `LocaleProvider` becoming bound. Because `PrincipalLocaleProvider.getLocale()` returns
  `Optional.empty()` when no principal is bound and no request context is set, `I18nServiceImpl`
  continues to use its `defaultLocale` — identical output.
- Deployments that adopt the feature: set
  `JUDO_PLATFORM_SUPPORTED_LANGUAGES=en-US,hu-HU`, `JUDO_PLATFORM_DEFAULT_LANGUAGE=en-US`, ensure
  Keycloak includes the `locale` claim in the ID/access token (default mapper "locale" ships in
  every realm), author message bundles per the JUDO i18n conventions (or, until the model layer
  supports authoring, hand-write them into an app bundle).

## Open Questions (resolved)

- **Q1 → resolved:** use `@Reference(policyOption = ReferencePolicyOption.GREEDY) Context context;`
  in `PrincipalLocaleProviderComponent`. Precedent:
  `DefaultPrincipalVariableResolverComponent.java` (same bundle) does exactly this.
- **Q2 → resolved:** no re-export needed. `judo-runtime-core-dispatcher/pom.xml:67` declares
  `<Export-Package>hu.blackbelt.judo.runtime.core.dispatcher.*;version=${project.version}</Export-Package>`,
  which already covers `.environment.PrincipalLocaleProvider`.
