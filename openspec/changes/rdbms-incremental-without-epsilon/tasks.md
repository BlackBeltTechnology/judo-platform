## 1. Stopgap
- [x] 1.1 `epsilon-runtime` in the `judo-services-persistence` feature
- [x] 1.2 Mandatory `hu.blackbelt.epsilon.runtime.execution.impl` import in `judo-services-persistence`
- [x] 1.3 Pre-hook failure classifier (`classifyCompletion`)
- [x] 1.4 `SchemaCompatibilityKarafTest` (TP-28, TP-29, TP-30; its TP-37 case is dropped by 5.3) and classifier unit test (TP-31)
- [x] 1.5 This spec delta

## 5. Revert stopgap
- [x] 5.1 Remove `epsilon-runtime` from `judo-services-persistence` and the Epsilon import (keep 1.3)
- [x] 5.2 Pin `judo-meta-rdbms-version` to the Epsilon-free build (release-version bookkeeping done by the orchestrator)
- [x] 5.3 `SchemaCompatibilityKarafTest` no-Epsilon assertion (TP-32); TP-37 dropped
- [x] 5.4 This spec delta
