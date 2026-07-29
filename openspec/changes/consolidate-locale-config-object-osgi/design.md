## Context

Verified against the tree at HEAD of `feature/JNG-6415_MultiLanguageSupport`:

- `judo-platform-services/judo-services-dispatcher-osgi/.../DefaultActorResolverComponent.java`
  (lines 42–89) exposes four `@AttributeDefinition`s on its inner `Config` interface
  (`principalLocaleAttribute`, `supportedLanguages`, `defaultLanguage`, `browserLanguageCheck`)
  and threads them into `DefaultActorResolver.builder()` as four separate setter calls.
- `judo-platform-services/judo-services-dispatcher-osgi/.../PrincipalLocaleProviderComponent.java`
  (lines 46–72) exposes three `@AttributeDefinition`s and calls the 4-arg
  `new PrincipalLocaleProvider(context, attr, csv, default)` ctor.
- `judo-services-dispatcher-osgi/pom.xml` declares `judo-runtime-core-dispatcher` as a direct
  dependency; `runtime-core-dispatcher/pom.xml` declares `judo-runtime-core-security` as a direct
  dependency → `PrincipalLocaleConfig` reaches the OSGi bundle transitively. No pom edit is
  needed.

Runtime-core's `consolidate-locale-config-object` change has removed the per-scalar setters on the
`DefaultActorResolver` builder and the per-scalar ctor on `PrincipalLocaleProvider`, and delivers
the four settings as a single immutable value object,
`hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig` (Lombok `@Value @Builder`,
memoized `getParsedSupportedLanguages()`, `isEnabled()` gate, `browserLanguageCheck` defaults to
`Boolean.TRUE` via `@Builder.Default`). See the runtime-core repo's
`openspec/changes/consolidate-locale-config-object/` for the upstream design context.

## Goals / Non-Goals

**Goals**
- Restore compile-time and runtime parity between `judo-platform` and the refactored
  `judo-runtime-core`.
- Keep the OSGi surface visible to operators (`@AttributeDefinition` keys, defaults, descriptions;
  ConfigAdmin PIDS; env-var mappings; config-template) **byte-identical** to what
  `wire-principal-locale-osgi` shipped.
- Two files, ≤ 15 line diff each. Mechanical translation. No behavioural change.

**Non-Goals**
- No OSGi Config renaming, no key deprecation, no default-value change.
- No pom dependency edits — `PrincipalLocaleConfig` flows in through the existing
  `runtime-core-dispatcher → runtime-core-security` transitive edge.
- No changes to `DispatcherServiceActivator` PIDS or `DispatcherServiceActivator.template`. Those
  drive ConfigAdmin propagation of the property keys; they stop at the component boundary.
- No changes to `judo-platform-config-templates`. Env-var → property-name mapping is unaffected.
- No back-compat shim in `judo-runtime-core`. The runtime-core builder no longer accepts the four
  per-scalar setters; that's the contract this change adapts to.

## Decisions

### D1. Build the `PrincipalLocaleConfig` at the OSGi boundary, not earlier

**Decision:** each of the two OSGi components builds its own `PrincipalLocaleConfig` locally in its
`@Activate` method from `Config` accessor calls. Do **not** introduce a shared factory bean.

**Rationale:** the two components have *different* Config surfaces (the actor-resolver exposes
`browserLanguageCheck`; the locale-provider does not). A shared `@Reference PrincipalLocaleConfig`
service would either force one Config shape on both or require exposing the same four keys on both
components (breaking `wire-principal-locale-osgi`'s deliberate omission on the provider). The
local-build pattern preserves the design difference cleanly.

**Alternatives rejected:**
- New OSGi `PrincipalLocaleConfigComponent` service registered from either Config: adds a
  cross-component dependency and startup-ordering risk (`I18nServiceImpl` binds the provider
  greedily; a delayed config bean would block that).
- Shared static builder helper: no state to reuse; each component's four getter calls are already
  minimal.

### D2. `browserLanguageCheck` on the `PrincipalLocaleProviderComponent` side

**Decision:** the component's Config does **not** grow a `browserLanguageCheck` attribute. The
`PrincipalLocaleConfig.Builder` defaults it to `Boolean.TRUE` via `@Builder.Default`, and the
provider's runtime consumption of that boolean (in `PrincipalLocaleResolver.matchSupportedLanguage`
against a captured `Accept-Language` header) is already gated separately by whether the header was
captured — an anonymous-request concern not implemented in this OSGi component.

**Rationale:** matches `wire-principal-locale-osgi` design intent verbatim. Operators who set
`JUDO_PLATFORM_BROWSER_LANGUAGE_CHECK=false` see it applied through
`DefaultActorResolverComponent`'s builder (which does receive that key); the provider component
never consumed it and still won't.

**Alternatives rejected:**
- Add `browserLanguageCheck` to `PrincipalLocaleProviderComponent.Config`: would change the OSGi
  surface — an operator-visible key with a new PID entry — which the "no OSGi surface change" goal
  forbids. Also inconsistent with the provider's actual read-path.
- Pass `Boolean.FALSE` explicitly to the builder here: contradicts the pre-refactor default-on
  reading of an anonymous `Accept-Language` header when the wider anonymous path is turned on.

### D3. Transitive `PrincipalLocaleConfig` visibility — no pom edit

**Decision:** rely on the existing
`judo-runtime-core-dispatcher → judo-runtime-core-security` Maven edge to bring
`PrincipalLocaleConfig` onto the compile classpath. Do **not** add a direct
`judo-runtime-core-security` dependency to `judo-services-dispatcher-osgi/pom.xml`.

**Rationale:** the runtime-core refactor's design D1 pinned the value type to
`judo-runtime-core-security`, co-located with `PrincipalLocaleResolver`, precisely because
downstream modules that already depend on `runtime-core-dispatcher` transitively see it. Adding a
redundant direct dep in the platform bloats the module graph. The bnd plugin will emit
`hu.blackbelt.judo.runtime.core.security` as a new `Import-Package` line automatically once the
component sources reference the class — verify via `mvn -am install` and checking the bundle
manifest (task 1.4).

**Alternatives rejected:**
- Add `judo-runtime-core-security` as a direct dep "for clarity" — trade-off is negative: extra
  version-management surface, an obligation to keep it in lockstep with `runtime-core-dispatcher`,
  and no additional runtime guarantee (Maven picks the transitive version anyway).

### D4. Runtime-core version bump comes first

**Decision:** task 0 bumps `<judo-runtime-core-version>` before any source edit. Attempting the
source edits without the bump means `PrincipalLocaleConfig` doesn't exist on the classpath and the
edits won't compile.

**Rationale:** obvious, but easy to miss because the pin uses a long
`timestamp_sha_branch` string.

## Risks / Trade-offs

- **Ordering risk:** if task 0 selects a runtime-core snapshot older than the
  `consolidate-locale-config-object` commit, task 1.4/2.4 will fail with a "cannot find symbol
  `PrincipalLocaleConfig`" compile error. Recovery: bump to a newer snapshot and re-run.
- **Bundle `Import-Package` shift:** the manifest will gain
  `hu.blackbelt.judo.runtime.core.security;version=…`. This is only a risk if a downstream
  assembly pins bundle imports narrowly; the JUDO Karaf feature XML uses OBR-style resolution and
  does not pin. Task 4.1 catches it if it becomes an issue.
- **Karaf smoke depends on local Docker/PostgreSQL:** task 4.2 is environmentally gated (same skip
  documented in JNG-6415 task 7.1 in runtime-core). If Docker isn't available, running the unit
  build (task 4.1) and confirming the bundle activates in a plain Karaf shell is a sufficient
  substitute — the refactor is behaviour-preserving and the runtime-core repo has integration
  coverage.

## Migration Plan

1. Bump `<judo-runtime-core-version>` to a snapshot containing the runtime-core refactor.
2. Land both component edits in the **same commit** as the version bump so the tree is never in a
   state where the pinned runtime-core has removed the per-scalar setters but the platform still
   calls them.
3. Run task 4 verifications.

No data migration. No env-var / property renames. No Karaf `cfg` migration. Existing deployments
consume the new bundle transparently on next update.

## Open Questions

_None._ Scope is fixed by the runtime-core `consolidate-locale-config-object` change.
