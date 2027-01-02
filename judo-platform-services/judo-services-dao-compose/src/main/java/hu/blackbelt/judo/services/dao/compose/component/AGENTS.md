# AGENTS.md — `judo-platform-services/judo-services-dao-compose/src/main/java/hu/blackbelt/judo/services/dao/compose/component`

DS component that wraps the DAO with `UserManagedWrappedDao` and registers it as `DAO`.

| File | Purpose |
| --- | --- |
| `UserManagerdWrapperDaoComponent.java` | Registers `UserManagedWrappedDao` as `DAO`, built from the `context`, `dao` and `identifierProvider` references and `Config.userManagerEnabled`. Bug: `activate` declares a local `userManagerdWrapperDao` that shadows the field, so the field stays null and `bindUserManager`/`unbindUserManager` never update the wrapper. The `userManager` reference is static (no `policy`) and is read in `activate`. |
