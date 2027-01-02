# AGENTS.md — `judo-platform-services/judo-services-karaf-model-deployer/src/main/java/hu/blackbelt/judo/services/karaf/model/deployer`

Felix fileinstall deployer: loads `.psm`/`.esm` model files and registers each as a `PsmModel` or `EsmModel` service.

| File | Purpose |
| --- | --- |
| `ModelDeployer.java` | `ArtifactInstaller` for `.psm`, `.psm.model`, `.esm`, `.esm.model`. Keeps `hashCodes`, `modelRegistrations` and `modelNames` keyed by absolute path. Posts `MODEL_CHANGED` events. `install` over an existing registration only warns, and the old service stays registered, untracked. `uninstall` never removes the `modelNames` entry. `createVersionFromTime` and `defaultAcceptedVersionRange` are unused. |
