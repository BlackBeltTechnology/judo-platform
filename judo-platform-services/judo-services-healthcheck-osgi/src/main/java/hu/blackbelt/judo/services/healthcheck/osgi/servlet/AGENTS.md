# AGENTS.md — `judo-platform-services/judo-services-healthcheck-osgi/src/main/java/hu/blackbelt/judo/services/healthcheck/osgi/servlet`

Servlet layer of the OSGi health check endpoint: the HTTP servlet, its metatype configurations, and one serializer per output type (JSONP reuses the JSON serializer).

| File | Purpose |
| --- | --- |
| `CombinedExecutionResult.java` | Groups a `HealthCheckExecutionResult` list: `getHealthCheckResult()` returns the most severe status, and an empty list uses the given status. `getHealthCheckMetadata()` throws `UnsupportedOperationException`. |
| `DefaultHttpContext.java` | `HttpContext` with no security: `handleSecurity` always returns `true`, `getResource` and `getMimeType` return `null`. |
| `HealthCheckExecutorServlet.java` | Servlet on `servletPath` and `servletPath.<format>` (html, json, jsonp, txt, verbose.txt). Request `timeout` goes through `Integer.valueOf`, so a non-numeric value throws. `getStatusMapping` throws `IllegalArgumentException` on a bad `httpStatus`. |
| `HealthCheckExecutorServletConfiguration.java` | Package-private metatype annotation for the servlet factory config: `servletPath()`, `httpStatusMapping()`, `timeout()` (`-1` keeps the executor default), `tags()`, `format()`, `allowed_formats()`, `disabled()`. |
| `ResultHtmlSerializer.java` | Renders the HTML page in `serialize(Result, List, List, boolean)`, escaping text with `escapeHtml`, except exception stack traces, written raw inside `<!-- -->`. Exception entries open `<span style='width:20px'/>` with no `</span>`; HTML ignores the `/`, so the span stays open. |
| `ResultHtmlSerializerConfiguration.java` | Package-private metatype annotation with `styleString()`. Default CSS is the constant `CSS_STYLE_DEFAULT`, which colours rows by `.status*` class. |
| `ResultJsonSerializer.java` | Serializes to JSON in `serialize(Result, List, String, boolean)`. Writes the literal key `overallResult`; the constant `OVERALL_RESULT_KEY` is unused. The `jsonpCallback` is prepended unvalidated. |
| `ResultTxtSerializer.java` | Renders only the overall status as plain text in `serialize(Result)`, for load balancers that read one word. No check or log data is written. |
| `ResultTxtVerboseSerializer.java` | Fixed-width text table in `serialize(Result, List, boolean)` and `serialize(String, List, boolean)`. `colWidthLog` is `totalWidth` minus the other three widths, with no check for a negative value. |
| `ResultTxtVerboseSerializerConfiguration.java` | Package-private metatype annotation for `ResultTxtVerboseSerializer`: `totalWidth()` (140), `colWidthName()` (30), `colWidthResult()` (25), `colWidthTiming()` (22). Widths are character counts; the sum is not checked. |
