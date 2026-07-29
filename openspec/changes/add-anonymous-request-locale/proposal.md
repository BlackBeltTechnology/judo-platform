## Why

`judo-runtime-core` PR `feature/JNG-6415_MultiLanguageSupport` shipped two runtime pieces
for anonymous-request locale handling:

- `hu.blackbelt.judo.runtime.core.RequestLocaleHolder` — a thread-local BCP-47 tag holder
- `hu.blackbelt.judo.runtime.core.jaxrs.cxf.interceptors.AcceptLanguageCaptureInterceptor` — a
  CXF `AbstractPhaseInterceptor<Message>` at `Phase.RECEIVE` that reads the incoming
  `Accept-Language` header and calls `RequestLocaleHolder.set(...)` on every request (writing
  `null` when the header is absent, so a pooled thread never observes a stale value).

The companion change `wire-principal-locale-osgi` (JNG-6415) delivered platform-side OSGi
wiring for the **authenticated** path — `PrincipalLocaleProvider` is registered as a
`LocaleProvider` service and reads `RequestLocaleHolder` on the anonymous branch of its
resolution logic.

**However, the capture side is not wired.** No component in `judo-services-cxf-osgi` today
registers the `AcceptLanguageCaptureInterceptor` on the model's CXF bus, so
`RequestLocaleHolder` never receives a value from real HTTP traffic. Anonymous requests fall
through to the framework default regardless of what `Accept-Language` the browser sent.

The goal for this change is narrow and concrete: **when an unauthenticated HTTP request
arrives at a JUDO app with an `Accept-Language: <tag>` header, the tag SHALL be captured
into `RequestLocaleHolder` in the request's processing thread before any operation runs,
so `PrincipalLocaleProvider.getLocale()` can honor it for message-bundle lookups.**

## What Changes

One new OSGi component in `judo-services-cxf-osgi`, plus its activator wiring. Mirrors the
existing `FaultInterceptorComponent` / `addFaultInterceptor(modelName)` pattern exactly.

### 1. Add `AcceptLanguageCaptureInterceptorComponent` (cxf-osgi)

- New OSGi component in
  `judo-services-cxf-osgi/src/main/java/hu/blackbelt/judo/services/cxf/osgi/component/AcceptLanguageCaptureInterceptorComponent.java`.
- `@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)`.
- No `@ObjectClassDefinition` config attributes — the interceptor has no runtime
  parameters. `configurationPolicy = REQUIRE` is retained because `CxfActivator` creates a
  factory config per deployed model (each with `judo.model.name=<name>` and
  `interceptor.direction=in`); this ensures one interceptor instance per model bus.
- `@Activate` instantiates the runtime-core `AcceptLanguageCaptureInterceptor` and
  registers it as a `org.apache.cxf.interceptor.Interceptor` OSGi service, propagating the
  component's ConfigAdmin properties (including `judo.model.name` and
  `interceptor.direction=in`) so `CxfContext`'s existing
  `INTERCEPTORS_IN_FILTER_KEY` LDAP filter can bind it to the right bus.
- `@Deactivate` unregisters the service inside a try/catch (Exception), matching the
  existing shutdown idiom of `FaultInterceptorComponent`.

### 2. Register per-model factory config in `CxfActivator`

- Add `ACCEPT_LANGUAGE_CAPTURE_INTERCEPTOR_PID` constant referencing the new component's
  class name.
- Add `addAcceptLanguageCaptureInterceptor(String modelName)` method that
  `configAdmin.createFactoryConfiguration(PID, "?").update(props)` with `CREATED_BY`,
  `JUDO_MODEL_NAME=modelName`, and `INTERCEPTOR_DIRECTION=INTERCEPTOR_DIRECTION_IN`.
- Call this method from `install(final String modelName)` alongside the other interceptor
  registrations.
- Add the same PID to the cleanup loop in `removeInterceptors(final String modelName)` so
  bundle stop / model uninstall tears down the factory config symmetrically.

### Explicitly out of scope for this change

- Consumers of `RequestLocaleHolder` — the reading side (`PrincipalLocaleProvider`) already
  ships in `judo-runtime-core` (JNG-6415) and is wired by `wire-principal-locale-osgi`.
- Message-authoring surface (ESM/JSL DSL + Tatami generator for `_<lang>.properties`) —
  separate epic, unblocks visible Hungarian in HTTP response bodies but not part of this
  change.
- Frontend `Accept-Language` selection (i.e. the browser deciding what to send) — pure
  client concern, out of scope.
- Config knob to toggle capture on/off — deliberately omitted. The interceptor's contract
  is that `RequestLocaleHolder.set(...)` is safe to call unconditionally (writes `null`
  when header absent, no stale-value risk on pooled threads), so an opt-out attribute has
  no user benefit and expands the surface area.
- Env vars, feature.xml bundle additions, `pom.xml` version bumps, config-template edits —
  none required.

## Capabilities

### New Capabilities

- `anonymous-request-locale-wiring`: OSGi wiring that registers a per-model CXF `in`
  interceptor which captures the request's `Accept-Language` header into
  `RequestLocaleHolder` at `Phase.RECEIVE`, so downstream consumers reading the holder
  (notably `PrincipalLocaleProvider`'s anonymous branch, wired by
  `wire-principal-locale-osgi`) can honor browser-supplied language preferences on
  unauthenticated requests.

### Modified Capabilities

- `cxf` — `CxfActivator.install(modelName)` gains one more per-model factory-config
  creation call and one more cleanup entry in `removeInterceptors(...)`.

## Impact

- **judo-platform-services / judo-services-cxf-osgi**: one new source file, one file edited
  (`CxfActivator.java`). No new Maven dependencies (`judo-runtime-core-jaxrs-cxf`, which
  hosts `AcceptLanguageCaptureInterceptor`, is already a `compile` dependency — verified in
  `judo-services-cxf-osgi/pom.xml`).
- **judo-platform-config-templates**: not touched.
- **judo-platform-karaf-features**: not touched. `judo-runtime-core-jaxrs-cxf` is already
  installed by the existing `judo-services-cxf` feature; no new bundle needs to appear in
  the assembly.
- **Root `pom.xml`**: not touched. No new version property. `<judo-runtime-core-version>`
  is already at the JNG-6415 feature-branch tag from `wire-principal-locale-osgi`; the new
  interceptor class ships in that build.
- **Backward compatible**: the interceptor writes `null` to `RequestLocaleHolder` when the
  header is absent, matching today's observed value (unset thread-local ≈ `null`). No
  consumer sees a behavior change unless they were previously ignoring the holder — and
  the only known consumer (`PrincipalLocaleProvider`'s anonymous branch) is designed to
  handle `null` (falls through to `defaultLanguage`).
- **Companion follow-ups (not in this change)**:
  1. Message-authoring epic (ESM/JSL DSL + Tatami generator) — unblocks visible localized
     strings in HTTP response bodies. See `wire-principal-locale-osgi/proposal.md` §Companion
     follow-ups.
  2. Frontend `i18n-provider` reading the JWT `locale` claim — separate change, different
     repo.
