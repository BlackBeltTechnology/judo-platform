# AGENTS.md — `judo-platform-northwind-esm-report/src/main/resources/report/InternationalOrderInfo`

JasperReports templates for the international order info printout and its `OrderItem` subreport. The `.jasper` files are compiled binaries beside the `.jrxml` sources.

| File | Purpose |
| --- | --- |
| `.gitignore` | Git ignore list for compiled reports. Both entries start with `#`, so git reads them as comments and ignores nothing: `#/OrderItem.jasper`, `#/InternationalOrderInfo.jasper`. |
| `InternationalOrderInfo.jasper` | Binary Java serialization, version 5 (file utility). Contains the name `InternationalOrderInfoDataAdapter`. Edit the `.jrxml` instead; this file is not reviewable text. |
| `InternationalOrderInfo.jrxml` | Main report `InternationalOrderInfo`, data adapter `InternationalOrderInfoDataAdapter`. Parameter `logojpg` feeds the logo; `logopng` is declared but never read. Subreport `OrderItem.jasper` receives `$F{items}` via `OrderItemDataSource`. Subdataset `items` is never used. `totalPrice` sits in pageFooter, so it repeats on every page. |
| `InternationalOrderInfoDataAdapter.jrdax` | JasperReports data adapter `InternationalOrderInfoDataAdapter`. `providerClass` names `hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoDataSourceProvider`; that class is not in this directory. |
| `OrderItem.jasper` | Binary Java serialization, version 5 (file utility). Contains the name `OrderItemDataAdapter`. Edit the `.jrxml` instead; this file is not reviewable text. |
| `OrderItem.jrxml` | Subreport `OrderItem`, data adapter `OrderItemDataAdapter`, one row per item. Prints only `productName`, `quantity` and `unitPrice`. Fields `discount`, `categoryName` and `price` are declared but never printed. |
