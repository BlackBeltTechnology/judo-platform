# AGENTS.md — `judo-platform-northwind-esm-report/src/main/java/hu/blackbelt/judo/platform/northwind/esm/report/internationalOrderInfo`

Jasper and DOCX/PDF report generators for `InternationalOrderInfo`, with its Jasper data source and data source provider.

| File | Purpose |
| --- | --- |
| `InternationalOrderInfoDataSource.java` | Jasper bean data source: `InternationalOrderInfoDataSource(InternationalOrderInfo)` and `(Collection<InternationalOrderInfo>)`. Beans are copied into an `ImmutableList`, so null entries throw. Extends `AbstractDataSource`. |
| `InternationalOrderInfoDataSourceProvider.java` | `JRDataSourceProvider`. `create` ignores its `report` argument and returns 10 generated orders with 40 items each. `getFields` declares 10 fields; `getHasHeavyItem` is a getter-style field name, check it against the data bean. |
| `InternationalOrderInfoDocxReportWithVelocity.java` | Generates DOCX and PDF from `report/InternationalOrderInfoDocxReportWithFreemarker.docx` with `TemplateEngineKind.Freemarker`; comments say Velocity. PDF is converted from a temp `.docx`. File-overload and template streams are never closed. `optionsXwpf` is unused. |
| `InternationalOrderInfoJasperReport.java` | Jasper report runner: `generateInternationalOrderInfo(ReportUtil.OutpuType, InternationalOrderInfo, File|OutputStream)`. The File overload wraps `IOException` in `RuntimeException`. The stream overload calls `ReportUtil.getReport(..., "OrderItem")` and discards the result. |
