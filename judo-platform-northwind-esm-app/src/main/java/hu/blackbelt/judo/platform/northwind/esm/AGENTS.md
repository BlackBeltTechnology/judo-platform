# AGENTS.md — `judo-platform-northwind-esm-app/src/main/java/hu/blackbelt/judo/platform/northwind/esm`

OSGi components of the Northwind ESM app: the `ChangeShipment` operation and an `OperationCallInterceptor` for `InternationalOrderInfo`.

| File | Purpose |
| --- | --- |
| `ChangeShipmentImpl.java` | OSGi `@Component` implementing `ChangeShipment`. `apply(Order, ShipmentChange)` runs DAO queries, logs them, writes report files to the cwd, then throws `AlreadyShippedException`, or `RuntimeException` when the DOCX or PDF report fails. Static `SEARCH1`/`SEARCH2` are unused. `generateReport` keeps only the last exception. |
| `InternationalOrderInfoInterceptor.java` | OSGi `OperationCallInterceptor` for `InternationalOrderInfo` refresh, create, update, list and validate operations. `postCall` replaces `comments` with one `Comment` by `General Joe`, note `Hey, ` + `customDescription` (the data bean has customsDescription, with an s), discarding existing values. `operationsToIntercept` is cached on first call. |
