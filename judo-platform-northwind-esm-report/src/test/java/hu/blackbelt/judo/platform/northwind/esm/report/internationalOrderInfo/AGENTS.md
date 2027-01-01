# AGENTS.md — `judo-platform-northwind-esm-report/src/test/java/hu/blackbelt/judo/platform/northwind/esm/report/internationalOrderInfo`

Tests that generate the international order info report in DOCX, PDF, HTML, CSV and XLSX. Output goes to `target/test-classes`; the tests make no assertions on the result.

| File | Purpose |
| --- | --- |
| `InternationalOrderInfoDocxReportTest.java` | Tests `generateInternationalOrderInfoDocx` and `generateInternationalOrderInfoPdf` with `createInternationalOrderInfo(40)`. The static block's active `PhysicalFonts.setRegex` call whitelists font names; the commented-out line says "never matches", but its regex matches every name not starting with `Cochin`. Locals `trs`, `ddd`, `ff`, `ffd` are unused. |
| `InternationalOrderInfoJasperReportTest.java` | Four tests call `generateInternationalOrderInfo` with PDF, HTML, CSV and XLSX from `ReportUtil.OutpuType`. Each test writes one file with a timestamp in its name and checks nothing; a failing render only fails through an exception. |
