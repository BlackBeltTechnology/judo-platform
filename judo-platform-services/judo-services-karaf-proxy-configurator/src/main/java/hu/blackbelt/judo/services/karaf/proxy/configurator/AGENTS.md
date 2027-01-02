# AGENTS.md — `judo-platform-services/judo-services-karaf-proxy-configurator/src/main/java/hu/blackbelt/judo/services/karaf/proxy/configurator`

Karaf HTTP proxy configurator: one component that adds or removes a proxy rule.

| File | Purpose |
| --- | --- |
| `ProxyConfigurator.java` | Component for configuration PID `proxy`. `activate` calls `ProxyService.addProxy(url(), proxyTo(), balancingProxy())`, `deactivate` calls `removeProxy(url())`. All three attributes are required with no defaults. |
