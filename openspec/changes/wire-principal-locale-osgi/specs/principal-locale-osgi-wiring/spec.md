# Principal Locale OSGi Wiring Specification

## Purpose

Bind the `judo-runtime-core` principal-locale resolution machinery into the OSGi runtime so that
authenticated requests dispatched through the JUDO Platform receive backend message bundles in the
locale carried by the user's OIDC `locale` claim (filtered against a declared supported-language
set), with a system-wide fallback default.

## Architecture

Two OSGi components in `judo-services-dispatcher-osgi`, both configured through
`DispatcherServiceActivator`'s existing PIDS map and driven by three `JUDO_PLATFORM_*` environment
values via `judo-platform-config-templates`:

- `DefaultActorResolverComponent` (extended) — receives `supportedLanguages`, `defaultLanguage`,
  `browserLanguageCheck` and passes them to `hu.blackbelt.judo.runtime.core.dispatcher.DefaultActorResolver`.
- `PrincipalLocaleProviderComponent` (new) — instantiates
  `hu.blackbelt.judo.runtime.core.dispatcher.environment.PrincipalLocaleProvider` with the same
  three parameters plus the tracked `Context`, and registers it as
  `hu.blackbelt.osgi.i18n.api.LocaleProvider`. `I18nServiceImpl` binds it via its optional
  `@Reference` and uses the resolved locale for every message-bundle lookup.

The `DispatcherServiceActivator.template` config template gains three
`${envKey!"<default>"}` lines so environment values flow through the configset generator into
ConfigAdmin.

## Requirements

### Requirement: `DefaultActorResolverComponent` accepts principal-locale configuration

`DefaultActorResolverComponent` SHALL expose three additional configuration attributes —
`supportedLanguages` (string, default `""`), `defaultLanguage` (string, default `"en-US"`), and
`browserLanguageCheck` (boolean, default `false`) — and SHALL thread them into the
`DefaultActorResolver` builder unchanged.

#### Scenario: All three values supplied via ConfigAdmin

- **GIVEN** ConfigAdmin has been populated with `supportedLanguages=en-US,hu-HU`,
  `defaultLanguage=en-US`, `browserLanguageCheck=false` for the component's PID
- **WHEN** `DefaultActorResolverComponent.activate(...)` runs
- **THEN** `DefaultActorResolver.builder()` SHALL be invoked with those three values and register
  the resulting resolver as `ActorResolver`

#### Scenario: Config attributes absent

- **GIVEN** ConfigAdmin has no override for the three attributes
- **WHEN** the component activates
- **THEN** the resolver SHALL be built with the default values (`""`, `"en-US"`, `false`), matching
  the behaviour of pre-JNG-6415 deployments (no observable difference for consumers)

### Requirement: `PrincipalLocaleProviderComponent` registers `LocaleProvider`

The platform SHALL provide an OSGi component that instantiates a `PrincipalLocaleProvider` and
registers it as a `hu.blackbelt.osgi.i18n.api.LocaleProvider` service, so that
`I18nServiceImpl`'s optional `@Reference LocaleProvider` becomes bound in every JUDO Karaf
deployment.

#### Scenario: `LocaleProvider` service is registered on activation

- **GIVEN** the `judo-services-dispatcher-osgi` bundle is started
- **AND** ConfigAdmin has populated `PrincipalLocaleProviderComponent`'s PID with valid values
- **WHEN** `PrincipalLocaleProviderComponent.activate(...)` runs
- **THEN** exactly one `LocaleProvider` service SHALL be registered by that bundle

#### Scenario: `I18nServiceImpl` binds the provider

- **GIVEN** `PrincipalLocaleProviderComponent` has registered a `LocaleProvider`
- **WHEN** `I18nServiceImpl` (from `osgi-i18n-resourcebundle`) is activated in the same framework
- **THEN** its optional `@Reference LocaleProvider` SHALL be bound to the platform-registered
  provider (verified via `service:list LocaleProvider` and `bundle:services` in Karaf)

#### Scenario: Component unregisters cleanly on deactivation

- **GIVEN** the component is active
- **WHEN** its `@Deactivate` runs (bundle stop, ConfigAdmin delete)
- **THEN** the previously stored `ServiceRegistration` SHALL be unregistered inside a try/catch
  block; any exception SHALL be swallowed to preserve idempotent shutdown

### Requirement: Environment values flow through the config template

`hu.blackbelt.judo.services.dispatcher.osgi.DispatcherServiceActivator.template` SHALL substitute
the three environment values into the generated ConfigAdmin configset for the dispatcher activator.

#### Scenario: `JUDO_PLATFORM_SUPPORTED_LANGUAGES` set to `en-US,hu-HU`

- **GIVEN** `JUDO_PLATFORM_SUPPORTED_LANGUAGES=en-US,hu-HU` in the deployment environment
- **WHEN** the config-template generator runs
- **THEN** the generated `.cfg` for `DispatcherServiceActivator` SHALL contain
  `supportedLanguages = en-US,hu-HU`

#### Scenario: Environment unset

- **GIVEN** none of the three env vars are set
- **WHEN** the generator runs
- **THEN** the generated `.cfg` SHALL contain the three keys with their template defaults
  (`""`, `"en-US"`, `"false"`), preserving today's behaviour

### Requirement: End-to-end locale resolution for authenticated requests

For an authenticated request whose principal carries an OIDC `locale` claim, the platform SHALL
return message-bundle content in the resolved locale.

#### Scenario: Claim in supported set

- **GIVEN** `JUDO_PLATFORM_SUPPORTED_LANGUAGES=en-US,hu-HU`, `JUDO_PLATFORM_DEFAULT_LANGUAGE=en-US`
- **AND** the authenticated user's OIDC token contains claim `locale=hu-HU`
- **AND** a message key `greeting` exists in both `_hu.properties` (`Szia`) and default `.properties`
  (`Hello`) for a bundle registered with `I18nServiceImpl`
- **WHEN** a backend operation resolves the `greeting` key via the registered message interface
- **THEN** the returned string SHALL be `Szia`

#### Scenario: Claim not in supported set

- **GIVEN** `JUDO_PLATFORM_SUPPORTED_LANGUAGES=en-US,hu-HU`, `JUDO_PLATFORM_DEFAULT_LANGUAGE=en-US`
- **AND** the OIDC claim is `locale=de-DE`
- **WHEN** the operation resolves the key
- **THEN** the returned string SHALL be the `en-US` (default) value, i.e. `Hello`

#### Scenario: No claim present

- **GIVEN** the same platform config
- **AND** the OIDC token has no `locale` claim
- **WHEN** the operation resolves the key
- **THEN** the returned string SHALL be the `en-US` default value

#### Scenario: No principal (anonymous request)

- **GIVEN** the same platform config
- **AND** an anonymous request (no `JudoPrincipal` in context)
- **WHEN** the operation resolves the key
- **THEN** the returned string SHALL be the `en-US` default value (anonymous-request handling is a
  separate capability; see `add-anonymous-request-locale`)
