# Design: `add-anonymous-request-locale`

Companion to `wire-principal-locale-osgi`; both share JIRA ticket **JNG-6415**.

## Decisions

### D1 — Mirror the `FaultInterceptorComponent` idiom exactly

The existing `judo-services-cxf-osgi` module registers CXF interceptors through a well-
established idiom:

1. An OSGi `@Component` (e.g. `FaultInterceptorComponent`) instantiates the runtime-core
   interceptor class in its `@Activate` method and registers it as
   `org.apache.cxf.interceptor.Interceptor.class`, propagating the component's ConfigAdmin
   properties.
2. `CxfActivator.install(modelName)` creates a factory config for that component's PID with
   `judo.model.name=<name>` and `interceptor.direction=in|out|fault`, causing SCR to spin
   up one component instance per deployed model.
3. `CxfActivator.addCxfContext(modelName)` publishes an `INTERCEPTORS_IN_FILTER_KEY` LDAP
   filter that matches `(&(objectClass=Interceptor)(interceptor.direction=in)(judo.model.name=<name>))`,
   causing the CXF bus for that model to inject every matching interceptor.

`AcceptLanguageCaptureInterceptorComponent` follows this pattern step-for-step: same base
class shape, same registration mechanics, same `INTERCEPTOR_DIRECTION_IN` constant, same
try/catch shutdown idiom. This is the lowest-risk path — every existing production `in`
interceptor uses it — and requires zero new plumbing.

**Alternative considered:** register a **single, model-agnostic** interceptor with no
`judo.model.name` property, catching every bus regardless of model. Rejected: it would
break the existing filter contract and require a new LDAP filter variant in
`addCxfContext`. Per-model registration is idempotent (each model's CXF bus receives its
own interceptor instance, thread-local semantics unchanged), so the cost is negligible.

### D2 — No config attributes on the component

The interceptor takes no constructor arguments. Adding an empty `@ObjectClassDefinition`
just to have a `@Designate` would be pure boilerplate. `configurationPolicy = REQUIRE`
still works without `@Designate` — SCR activates on the presence of a matching factory
config; `@Designate` is only needed for typed config injection into the `@Activate` method
or for metatype-descriptor generation (admin UIs). We have neither need.

The `@Activate` method therefore takes only `ComponentContext`, and pulls
`judo.model.name` / `interceptor.direction` out of `componentContext.getProperties()`
implicitly by passing that Dictionary directly to `registerService(..., props)`.

### D3 — No env var, no config-template line, no user-facing knob

The interceptor's behavior is fully specified by its contract: capture `Accept-Language` on
every request, write `null` when absent. There is no operator-tunable choice.

**Alternative considered:** a `JUDO_PLATFORM_ACCEPT_LANGUAGE_CAPTURE=true|false` env var
to gate the interceptor. Rejected because:
- The only reason to switch it off would be to preserve pre-JNG-6415 anonymous-request
  behavior (default locale for everyone). That's a non-goal — the whole point of the
  feature is to honor `Accept-Language` on anonymous requests.
- The interceptor is measurably cheap: one header lookup + one thread-local write per
  request, with no I/O and no allocations beyond the captured `String`.
- Fewer knobs = fewer misconfigurations. `wire-principal-locale-osgi` already has four
  env vars in this feature area; adding a fifth without a use case works against
  operability.

If a future need arises, the knob can be added in a follow-up without breaking the wire
contract (default-on preserves current behavior).

### D4 — Feature.xml unchanged; no new bundles in the assembly

`hu.blackbelt.judo.runtime:judo-runtime-core-jaxrs-cxf` is already listed in the
`judo-services-cxf` feature of `judo-platform-karaf-features/src/main/feature/feature.xml`
(verified via `grep -A3 judo-services-cxf feature.xml`). That bundle carries both
`AcceptLanguageCaptureInterceptor` and `RequestLocaleHolder`. The new component class
lives inside `judo-services-cxf-osgi`, which is likewise already in the feature.

Zero feature.xml edits therefore required.

### D5 — TDD ordering

Per repo AGENTS.md rule 7, tests define behavior first:

1. Write `AcceptLanguageCaptureInterceptorComponentTest` verifying component activate →
   `Interceptor.class` service registered with propagated props; deactivate → service
   unregistered; deactivate-without-activate → no-op.
2. Confirm tests fail (component class doesn't exist yet).
3. Implement `AcceptLanguageCaptureInterceptorComponent` — minimal code to pass.
4. Extend `CxfActivator` and reactor-level verification — no new tests needed here because
   the per-model factory config wiring is exercised by every existing green
   `judo-platform-karaf-features` build (feature validation checks the composed bundle
   graph resolves) and by the live smoke test in tasks §6.

The interceptor's message-handling behavior is already covered by
`AcceptLanguageCaptureInterceptorTest` in `judo-runtime-core-jaxrs-cxf` (verified: 6 tests,
green on `feature/JNG-6415_MultiLanguageSupport`). We do not re-test that here — only the
OSGi wiring boundary.

## Risks & Mitigations

| Risk | Likelihood | Mitigation |
|---|---|---|
| Interceptor runs on every request including authenticated ones, potentially masking `principal.attributes.locale` | Low | `PrincipalLocaleProvider` prefers the principal path over `RequestLocaleHolder` (verified in `PrincipalLocaleProvider.getLocale()` — resolution order: actor stored locale → principal attribute → `RequestLocaleHolder` → default). Authenticated requests observe no change. |
| Thread-local leak in pooled CXF threads (thread reused for a subsequent unauthenticated request that lacks the header — sees a stale value) | Medium if not handled; low as designed | `handleMessage` unconditionally calls `RequestLocaleHolder.set(acceptLanguage)` including when the value is `null`. Next request always overwrites regardless. `handleFault` additionally clears. Verified in `AcceptLanguageCaptureInterceptor.java` L58–L69. |
| Interceptor fires **after** the operation dispatcher, so the holder isn't populated when needed | Low | Registered at `Phase.RECEIVE`, the earliest inbound CXF phase. Fires long before JAX-RS message-body reading, resource matching, or invocation. |
| Per-model factory-config approach creates N interceptor instances for N deployed models — memory/CPU overhead | Negligible | Each instance is a stateless `AbstractPhaseInterceptor<Message>` with no fields beyond `Phase.RECEIVE`. Existing `FaultInterceptor` uses the same shape at similar cardinality; no operational impact observed there. |
| `configurationPolicy = REQUIRE` without `@Designate` fails to activate | None (theoretical only) | SCR spec §112.5.3 confirms `REQUIRE` activates on a matching factory config; `@Designate` is orthogonal. `FaultInterceptorComponent` also has `REQUIRE` — same guarantee. |
| A future change to `judo-runtime-core-jaxrs-cxf`'s Import-Package could break our bnd analysis | Low | bnd's auto-`Import-Package` derives from bytecode references. Our new class references only `AcceptLanguageCaptureInterceptor` (already re-exported by that bundle — verified: `Export-Package: hu.blackbelt.judo.runtime.core.jaxrs.cxf.interceptors` in its manifest). Full reactor build with `karaf:verify` catches any regression. |

## Migration & rollout

- Zero-config activation: once the bundle is deployed, the interceptor takes effect on the
  next request. No env var, no config file, no restart of unaffected bundles.
- Rollback path: revert the two touched files (`AcceptLanguageCaptureInterceptorComponent.java`
  new; `CxfActivator.java` diff). The runtime-core classes are already deployed by
  `wire-principal-locale-osgi`'s runtime-core version bump — nothing to roll back on that
  side.
- No data-migration concerns (thread-local, not persisted).
- No API changes visible to model authors or JUDO app developers.

## Open questions

None. All decisions are captured above; behavior is fully specified by the linked runtime-
core classes' existing contracts.
