# AGENTS.md — `judo-platform-northwind-esm-report/src/main/java/hu/blackbelt/judo/platform/northwind/esm/report`

Package root of the Northwind ESM report module. It holds `NorthwindDataFactory`, the test-data factory; the report classes are in the subpackages.

| File | Purpose |
| --- | --- |
| `NorthwindDataFactory.java` | Static test-data factory: `createInternationalOrderInfo(int)`, `createInternationalOrderInfoCollection(int, int)`, `createOrderItem()`, `createProductInfo()`, `createCategoryInfo()`, `createShipperInfo()`. Values come from `PrimitiveFactory`. Delivery times use `LocalTime.now()` and `plusHours(10)`. Jasper imports (`JasperReport`, `JRDataSource`, ...) are unused. |
