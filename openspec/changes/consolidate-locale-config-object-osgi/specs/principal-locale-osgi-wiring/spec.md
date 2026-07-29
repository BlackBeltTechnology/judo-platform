## MODIFIED Requirements

### Requirement: `DefaultActorResolverComponent` accepts principal-locale configuration

`DefaultActorResolverComponent` SHALL expose four configuration attributes on its inner
`@ObjectClassDefinition Config` interface — `principalLocaleAttribute` (string, default `""`),
`supportedLanguages` (string, default `""`), `defaultLanguage` (string, default `"en-US"`), and
`browserLanguageCheck` (boolean, default `false`) — and SHALL thread them into the
`DefaultActorResolver` builder via a single **`PrincipalLocaleConfig`** value object
(`hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig`, `@Value @Builder`), passed to
`DefaultActorResolver.builder().localeConfig(...)`. The four `@AttributeDefinition` keys, types,
defaults, and descriptions SHALL remain byte-identical to `wire-principal-locale-osgi`.

> Rationale: `judo-runtime-core`'s `consolidate-locale-config-object` change removed the four
> per-scalar setters on `DefaultActorResolver.builder()` and delivers the same four settings as one
> immutable value object; this component's internal wiring adapts. No OSGi surface, PIDS entry, or
> ConfigAdmin key changes.

#### Scenario: All four values supplied via ConfigAdmin

- **GIVEN** ConfigAdmin has been populated with `principalLocaleAttribute=locale`,
  `supportedLanguages=en-US,hu-HU`, `defaultLanguage=en-US`, `browserLanguageCheck=false` for the
  component's PID
- **WHEN** `DefaultActorResolverComponent.activate(...)` runs
- **THEN** a `PrincipalLocaleConfig` SHALL be built with those four values and passed to
  `DefaultActorResolver.builder().localeConfig(...)`, and the resulting resolver SHALL be
  registered as `ActorResolver`

#### Scenario: Config attributes absent

- **GIVEN** ConfigAdmin has no override for the four attributes
- **WHEN** the component activates
- **THEN** the `PrincipalLocaleConfig` SHALL be built with the default values (`""`, `""`,
  `"en-US"`, `false`), and `PrincipalLocaleConfig.isEnabled()` SHALL return `false` because
  `principalLocaleAttribute` is blank — matching the pre-refactor "all tiers OFF" default

#### Scenario: OSGi surface unchanged

- **WHEN** the bundle is deployed against an existing Karaf instance that previously ran
  `wire-principal-locale-osgi`
- **THEN** operator-facing ConfigAdmin listings, `config:list`, and the env-var → key mapping in
  `DispatcherServiceActivator.template` SHALL show the same four keys with the same defaults and
  descriptions as before this change (`PrincipalLocaleConfig` is an internal implementation detail
  never surfaced through `@AttributeDefinition`)

### Requirement: `PrincipalLocaleProviderComponent` registers `LocaleProvider`

The platform SHALL provide an OSGi component that instantiates a `PrincipalLocaleProvider` and
registers it as a `hu.blackbelt.osgi.i18n.api.LocaleProvider` service, so that
`I18nServiceImpl`'s optional `@Reference LocaleProvider` becomes bound in every JUDO Karaf
deployment. The component SHALL construct the provider via the new
`new PrincipalLocaleProvider(context, PrincipalLocaleConfig)` ctor, building the
`PrincipalLocaleConfig` from the component's three existing `@AttributeDefinition`s
(`principalLocaleAttribute`, `supportedLanguages`, `defaultLanguage`).

> Rationale: `PrincipalLocaleProvider` in `judo-runtime-core` no longer accepts three loose scalar
> ctor args; it takes a single `PrincipalLocaleConfig`. This component adapts by building the
> value object at the OSGi boundary. The component's `@AttributeDefinition` set stays as it was,
> including the deliberate omission of `browserLanguageCheck` from the provider's Config surface
> (see `wire-principal-locale-osgi` design).

#### Scenario: `LocaleProvider` service is registered on activation

- **GIVEN** the bundle is active and ConfigAdmin has provided any (possibly all-defaults) values
  for the component's PID
- **WHEN** `PrincipalLocaleProviderComponent.activate(...)` runs
- **THEN** a `PrincipalLocaleConfig` SHALL be built from the three Config values, the provider
  SHALL be constructed via `new PrincipalLocaleProvider(context, principalLocaleConfig)`, and the
  provider SHALL be registered as a `LocaleProvider` OSGi service with the component's
  ConfigAdmin properties

#### Scenario: `I18nServiceImpl` picks up the provider

- **WHEN** the `LocaleProvider` service is registered
- **THEN** `I18nServiceImpl`'s optional `@Reference LocaleProvider` SHALL bind to it, and a
  subsequent `i18n.getMessage(...)` call SHALL delegate locale resolution to the provider
  (behavioural outcome unchanged from `wire-principal-locale-osgi`)

#### Scenario: `browserLanguageCheck` default is preserved via `@Builder.Default`

- **GIVEN** `PrincipalLocaleProviderComponent.Config` deliberately does not expose
  `browserLanguageCheck`
- **WHEN** the component builds the `PrincipalLocaleConfig`
- **THEN** the resulting `PrincipalLocaleConfig.getBrowserLanguageCheck()` SHALL return
  `Boolean.TRUE` (the `@Builder.Default` on the value type), matching the pre-refactor default-on
  reading of a captured `Accept-Language` header at the provider level, and this component SHALL
  NOT call `.browserLanguageCheck(...)` on the builder
