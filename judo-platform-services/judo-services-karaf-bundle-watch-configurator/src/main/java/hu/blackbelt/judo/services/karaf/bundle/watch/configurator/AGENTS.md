# AGENTS.md — `judo-platform-services/judo-services-karaf-bundle-watch-configurator/src/main/java/hu/blackbelt/judo/services/karaf/bundle/watch/configurator`

Karaf bundle-watch configurator: one component that adds or removes a watched URL.

| File | Purpose |
| --- | --- |
| `BundleWatchConfigurator.java` | Component for configuration PID `bundlewatcher`. `activate` calls `BundleWatcher.add(url())`, `deactivate` calls `remove(url())`. `url` is a required attribute with no default. |
