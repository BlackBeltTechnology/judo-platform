## 0. Prerequisite — pick up the runtime-core refactor

- [ ] 0.1 Bump `<judo-runtime-core-version>` in the root `pom.xml` to a snapshot built from the
      `feature/JNG-6415_MultiLanguageSupport` branch **after** the
      `consolidate-locale-config-object` commit (which lands
      `hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig` and removes the four
      per-scalar builder setters on `DefaultActorResolver` plus the 4-arg
      `PrincipalLocaleProvider` ctor). Follow the existing
      `1.0.6.<timestamp>_<sha>_feature_JNG_6415_MultiLanguageSupport` pinning convention.
- [ ] 0.2 `./mvnw -q -DskipTests -pl judo-platform-services/judo-services-dispatcher-osgi -am
      dependency:tree | grep judo-runtime-core-security` — confirm the security jar (which hosts
      `PrincipalLocaleConfig`) is on the module's classpath transitively via
      `judo-runtime-core-dispatcher`. **Do not** add a direct dependency; transitive resolution is
      the design intent from runtime-core.
- [ ] 0.3 `./mvnw -q -DskipTests -pl judo-platform-services/judo-services-dispatcher-osgi
      dependency:resolve` — expect a compile break in
      `DefaultActorResolverComponent`/`PrincipalLocaleProviderComponent` referencing the removed
      builder setters / ctor. Confirm the breakage is exactly the two files this change edits.

## 1. `DefaultActorResolverComponent` — collapse four builder calls into one

- [ ] 1.1 In
      `judo-platform-services/judo-services-dispatcher-osgi/src/main/java/hu/blackbelt/judo/services/dispatcher/osgi/component/DefaultActorResolverComponent.java`
      add the import
      `import hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig;`
- [ ] 1.2 In the `@Activate` method, replace the four builder calls
      ```java
      .principalLocaleAttribute(config.principalLocaleAttribute())
      .supportedLanguages(config.supportedLanguages())
      .defaultLanguage(config.defaultLanguage())
      .browserLanguageCheck(config.browserLanguageCheck())
      ```
      with
      ```java
      .localeConfig(PrincipalLocaleConfig.builder()
              .principalLocaleAttribute(config.principalLocaleAttribute())
              .supportedLanguages(config.supportedLanguages())
              .defaultLanguage(config.defaultLanguage())
              .browserLanguageCheck(config.browserLanguageCheck())
              .build())
      ```
      Order-independent within the builder chain, but keep it adjacent to the other
      `DefaultActorResolver.builder()` calls to preserve local readability.
- [ ] 1.3 **Do not touch** the inner `@ObjectClassDefinition Config` interface — the four
      `@AttributeDefinition`s (`principalLocaleAttribute`, `supportedLanguages`, `defaultLanguage`,
      `browserLanguageCheck`) keep their names, types, defaults, and descriptions verbatim.
- [ ] 1.4 `./mvnw -pl judo-platform-services/judo-services-dispatcher-osgi -am install` — green;
      manifest still exposes the component + still imports `hu.blackbelt.judo.runtime.core.dispatcher`
      and now also `hu.blackbelt.judo.runtime.core.security`.

## 2. `PrincipalLocaleProviderComponent` — collapse 3 ctor args into 1

- [ ] 2.1 In
      `judo-platform-services/judo-services-dispatcher-osgi/src/main/java/hu/blackbelt/judo/services/dispatcher/osgi/component/PrincipalLocaleProviderComponent.java`
      add the import
      `import hu.blackbelt.judo.runtime.core.security.PrincipalLocaleConfig;`
- [ ] 2.2 In the `@Activate` method, replace
      ```java
      PrincipalLocaleProvider provider = new PrincipalLocaleProvider(
              context,
              config.principalLocaleAttribute(),
              config.supportedLanguages(),
              config.defaultLanguage());
      ```
      with
      ```java
      PrincipalLocaleProvider provider = new PrincipalLocaleProvider(
              context,
              PrincipalLocaleConfig.builder()
                      .principalLocaleAttribute(config.principalLocaleAttribute())
                      .supportedLanguages(config.supportedLanguages())
                      .defaultLanguage(config.defaultLanguage())
                      .build());
      ```
      **Note on `browserLanguageCheck`**: this component's `Config` deliberately does not expose the
      gate (see `wire-principal-locale-osgi` design). `PrincipalLocaleConfig.Builder` defaults
      `browserLanguageCheck` to `Boolean.TRUE` via `@Builder.Default`; that matches the
      "consult the header when we see one" default-on the provider's read-path applied
      pre-refactor. **Do not** call `.browserLanguageCheck(...)` here.
- [ ] 2.3 **Do not touch** the inner `@ObjectClassDefinition Config` interface — the three
      `@AttributeDefinition`s keep their names, types, defaults, and descriptions verbatim.
- [ ] 2.4 `./mvnw -pl judo-platform-services/judo-services-dispatcher-osgi -am install` — green.

## 3. Verify no other consumers

- [ ] 3.1 `grep -rn "\\.principalLocaleAttribute\\|\\.supportedLanguages\\|\\.defaultLanguage\\|\\.browserLanguageCheck\\|new PrincipalLocaleProvider\\b" judo-platform-services judo-karaf-features judo-platform-config-templates --include="*.java"`
      → confirm the only remaining references are:
      - The two `@AttributeDefinition Config` methods (part of the OCD contract, untouched).
      - The `PrincipalLocaleConfig.builder()` calls added by tasks 1.2 and 2.2.
      - The `DispatcherServiceActivator` PIDS map string literals (property keys, not source
        references to the removed builder setters — these must stay for ConfigAdmin propagation).
- [ ] 3.2 `grep -rn "PrincipalLocaleConfig" judo-platform-services --include="*.java"` → exactly
      two hits (imports + one usage in each of the two component files).

## 4. Full build + downstream smoke

- [ ] 4.1 Full reactor `./mvnw clean install` green.
- [ ] 4.2 Karaf smoke on the northwind sample (if the local environment supports it): with
      `JUDO_PLATFORM_PRINCIPAL_LOCALE_ATTRIBUTE=locale`,
      `JUDO_PLATFORM_SUPPORTED_LANGUAGES=en-US,hu-HU`,
      `JUDO_PLATFORM_DEFAULT_LANGUAGE=en-US`, `JUDO_PLATFORM_BROWSER_LANGUAGE_CHECK=true`
      exported, boot the sample and confirm — same as pre-refactor:
      1. `config:list "(service.pid=hu.blackbelt.judo.services.dispatcher.osgi.component.DefaultActorResolverComponent)"`
         shows all four keys populated.
      2. `service:list hu.blackbelt.osgi.i18n.api.LocaleProvider` lists a registered
         `PrincipalLocaleProvider`.
      3. An authenticated request whose principal carries `locale=hu-HU` receives a Hungarian
         backend message (spot-check any localized message bundle key). Anonymous smoke behaviour
         with `Accept-Language: hu-HU` is out of scope for this change (it depends on
         `add-anonymous-request-locale` and lives on a separate path).
- [ ] 4.3 `openspec validate consolidate-locale-config-object-osgi` → valid.

## 5. Deferred / out of scope

- [ ] 5.1 Frontend template changes for propagating a client-chosen locale to the OIDC token or
      `Accept-Language` header — separate JNG ticket.
- [ ] 5.2 Anonymous-request path (interceptor + spec) — tracked by
      `add-anonymous-request-locale`.
