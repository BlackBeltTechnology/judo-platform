# Anonymous Request Locale OSGi Wiring Specification

## Purpose

Bind the `judo-runtime-core` anonymous-request locale-capture machinery
(`AcceptLanguageCaptureInterceptor` writing into `RequestLocaleHolder`) into the OSGi
runtime, so that unauthenticated HTTP requests carrying an `Accept-Language` header can
influence backend locale resolution through the fallback path of
`PrincipalLocaleProvider` (wired separately by `wire-principal-locale-osgi`).

## Architecture

One new OSGi component in `judo-services-cxf-osgi`:

- `AcceptLanguageCaptureInterceptorComponent` — a `@Component(immediate=true, configurationPolicy=REQUIRE)`
  that instantiates `hu.blackbelt.judo.runtime.core.jaxrs.cxf.interceptors.AcceptLanguageCaptureInterceptor`
  in `@Activate` and registers it as `org.apache.cxf.interceptor.Interceptor`, propagating
  the component's ConfigAdmin properties (`judo.model.name`, `interceptor.direction=in`).
  `@Deactivate` unregisters the service.

Plus one call site in `CxfActivator`:

- `install(final String modelName)` gains a call to `addAcceptLanguageCaptureInterceptor(modelName)`
  that creates a factory ConfigAdmin config for the new component's PID, one per deployed
  model. The `INTERCEPTORS_IN_FILTER_KEY` LDAP filter published by
  `addCxfContext(modelName)` matches on `interceptor.direction=in` and `judo.model.name`,
  causing the interceptor to be bound to that model's CXF bus.

- `removeInterceptors(final String modelName)` gains a symmetric cleanup entry deleting
  the factory config on model uninstall / bundle stop.

No env vars, no config-template changes, no feature.xml edits, no `pom.xml` version
bumps, no new dependencies.

## Requirements

### Requirement: `AcceptLanguageCaptureInterceptorComponent` registers a CXF `Interceptor`

The platform SHALL provide an OSGi component that, upon activation, instantiates
`AcceptLanguageCaptureInterceptor` from `judo-runtime-core-jaxrs-cxf` and registers it as
an `org.apache.cxf.interceptor.Interceptor` service with the component's ConfigAdmin
properties propagated, and that unregisters the service on deactivation.

#### Scenario: Component activates on a matching factory config

- **GIVEN** the `judo-services-cxf-osgi` bundle is started
- **AND** ConfigAdmin has a factory config for the component's PID with
  `judo.model.name=<AppName>` and `interceptor.direction=in`
- **WHEN** SCR activates the component instance
- **THEN** exactly one `org.apache.cxf.interceptor.Interceptor` service SHALL be
  registered by the `judo-services-cxf-osgi` bundle
- **AND** the service's properties SHALL include `judo.model.name=<AppName>` and
  `interceptor.direction=in` so `CxfContext`'s existing `INTERCEPTORS_IN_FILTER_KEY`
  filter matches it

#### Scenario: No matching factory config

- **GIVEN** ConfigAdmin has no factory config for the component's PID
- **WHEN** the bundle is started
- **THEN** the component SHALL NOT activate (as required by
  `configurationPolicy = REQUIRE`)
- **AND** no `Interceptor` service SHALL be registered by this component

#### Scenario: Component deactivates cleanly

- **GIVEN** the component is active with a registered service
- **WHEN** `@Deactivate` runs (bundle stop, factory config deletion)
- **THEN** the previously stored `ServiceRegistration` SHALL be unregistered inside a
  try/catch(Exception) block; any exception SHALL be swallowed to preserve idempotent
  shutdown

#### Scenario: Deactivate without prior activate

- **GIVEN** a fresh component instance whose `@Activate` has never run
- **WHEN** `@Deactivate` runs (edge case during SCR lifecycle races)
- **THEN** deactivation SHALL be a no-op — no NullPointerException, no
  double-unregister attempt

### Requirement: `CxfActivator` creates one factory config per deployed model

`CxfActivator.install(final String modelName)` SHALL create a ConfigAdmin factory
configuration for `AcceptLanguageCaptureInterceptorComponent` with the standard
per-model properties, and `CxfActivator.removeInterceptors(final String modelName)`
SHALL delete it symmetrically on model uninstall.

#### Scenario: A model is installed

- **GIVEN** an `AsmModel` service is registered with property `name=<AppName>`
- **AND** `<AppName>` is not equal to `targetDatasourceModelName`
- **WHEN** `CxfActivator.install("<AppName>")` runs
- **THEN** a new ConfigAdmin factory configuration for
  `AcceptLanguageCaptureInterceptorComponent`'s PID SHALL be created with properties
  `.__createdBy=hu.blackbelt.judo.services.cxf.osgi.CxfActivator`,
  `judo.model.name=<AppName>`, and `interceptor.direction=in`

#### Scenario: A model is uninstalled

- **GIVEN** a previously installed model `<AppName>` has an active factory config for
  the interceptor component
- **WHEN** `CxfActivator.removeInterceptors("<AppName>")` runs (as part of model
  uninstall or bundle stop)
- **THEN** the factory configuration created in the previous scenario SHALL be deleted
- **AND** the corresponding component instance SHALL deactivate (its
  `ServiceRegistration.unregister()` fires)

### Requirement: `Accept-Language` header is captured into `RequestLocaleHolder` for every request

Once the component is active for a model's CXF bus, every incoming HTTP request to that
model SHALL have its `Accept-Language` header (or `null` if absent) written to
`RequestLocaleHolder` before any operation-dispatch logic runs.

*(This requirement pins the observable behavior of the wiring. It restates the
runtime-core `AcceptLanguageCaptureInterceptor` contract in the platform context; that
class's own tests already cover the read/write mechanics.)*

#### Scenario: Request with `Accept-Language: hu-HU`

- **GIVEN** an anonymous HTTP request arriving with header `Accept-Language: hu-HU`
- **WHEN** CXF processes the message at `Phase.RECEIVE`
- **THEN** `RequestLocaleHolder.get()` on the request-processing thread SHALL return
  `"hu-HU"` for the remainder of that request's processing

#### Scenario: Request without `Accept-Language`

- **GIVEN** an anonymous HTTP request arriving without an `Accept-Language` header
- **WHEN** CXF processes the message at `Phase.RECEIVE`
- **THEN** `RequestLocaleHolder.get()` on the request-processing thread SHALL return
  `null` (explicitly written by the interceptor, not left from a previous request on
  the same pooled thread)

#### Scenario: Two consecutive requests on the same pooled thread

- **GIVEN** a Jetty/CXF worker thread has just finished a request that set the holder
  to `"hu-HU"`
- **WHEN** the same thread picks up a follow-up request that does NOT carry
  `Accept-Language`
- **THEN** `RequestLocaleHolder.get()` observed inside the second request SHALL return
  `null` (proving the always-set-even-when-absent semantic)

#### Scenario: Faulted request

- **GIVEN** the interceptor has set the holder to `"hu-HU"` on the `RECEIVE` phase
- **WHEN** a subsequent phase throws and CXF invokes `handleFault(message)` on the
  interceptor
- **THEN** `RequestLocaleHolder.get()` SHALL return `null` (cleared by
  `handleFault`), so a subsequent request on the same thread never observes stale data

### Requirement: Authenticated principal locale takes precedence over the captured header

The header-capture path SHALL NOT change resolution for authenticated requests whose
principal already carries a `locale` attribute (i.e. this change coexists with the
JNG-6415 authenticated-principal path wired by `wire-principal-locale-osgi`).

#### Scenario: Authenticated request with mismatched header and principal claim

- **GIVEN** `JUDO_PLATFORM_PRINCIPAL_LOCALE_ATTRIBUTE=locale`,
  `JUDO_PLATFORM_SUPPORTED_LANGUAGES=en-US,hu-HU`
- **AND** an authenticated request whose OIDC principal has `attributes.locale=hu-HU`
- **AND** the same request carries header `Accept-Language: en-US`
- **WHEN** `PrincipalLocaleProvider.getLocale()` resolves the locale for message-bundle
  lookup
- **THEN** the resolved locale SHALL be `hu-HU` (principal attribute wins over
  captured header, per `PrincipalLocaleProvider`'s existing resolution order)

#### Scenario: Anonymous request with header

- **GIVEN** the same platform configuration
- **AND** an anonymous request (no principal) carrying header `Accept-Language: hu-HU`
- **WHEN** `PrincipalLocaleProvider.getLocale()` resolves the locale
- **THEN** the resolved locale SHALL be `hu-HU` (captured header used as fallback,
  filtered against `supportedLanguages`)
