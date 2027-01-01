# AGENTS.md — `judo-platform-northwind-esm-report/src/main/resources/report/OrderItem`

Jasper report resources for the Northwind OrderItem report. Holds the data adapter descriptor only.

| File | Purpose |
| --- | --- |
| `OrderItemDataAdapter.jrdax` | JasperReports data adapter XML (mixed CRLF and LF line endings). Sets `providerDataAdapter` `name` to `OrderItemDataAdapter` and `providerClass` to `hu.blackbelt.judo.platform.northwind.esm.report.orderItem.OrderItemDataSourceProvider`. The class name is a plain string; renaming that class breaks the adapter without a compile error. |
