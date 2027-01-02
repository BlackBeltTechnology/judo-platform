# AGENTS.md — `judo-platform-northwind-esm-report/src/main/java/hu/blackbelt/judo/platform/northwind/esm/report/orderItem`

Jasper data source and data source provider for `OrderItem` rows of the Northwind ESM reports.

| File | Purpose |
| --- | --- |
| `OrderItemDataSource.java` | Jasper bean data source for `OrderItem`. Constructors `(OrderItem)` and `(Collection<OrderItem>)` copy into an `ImmutableList`, so null entries throw. `(InternationalOrderInfo)` assigns `param.getItems()` without copy or null check. |
| `OrderItemDataSourceProvider.java` | `JRDataSourceProvider`. `create` ignores its `report` argument and returns 100 generated items. `getFields` declares `discount` as `Integer`, but the factory in the parent package sets it from doubleValue with zero decimals. |
