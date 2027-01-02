# AGENTS.md — `judo-platform-services/judo-services-application-index/src/main/java/hu/blackbelt/judo/services/application/index`

Web application index: serves resources of registered web application bundles and `application_list.json`. Includes gzip response wrapping, a JSON streaming helper and a bundle tracker.

| File | Purpose |
| --- | --- |
| `ContentProcessorInfo.java` | Lombok `@Builder` value holder: `request`, `response`, `path`, `stream` for one content processor call. |
| `FilenameUtils.java` | Path utilities with javadoc from commons-io (1503 lines); imports `org.apache.commons.io.IOCase`. Public static methods `normalize`, `concat`, `getExtension`, `removeExtension`, `separatorsToUnix`. Read signatures only when editing. |
| `GZipServletOutputStream.java` | `ServletOutputStream` over `GZIPOutputStream`. `isReady` always returns true and `setWriteListener` is empty, so no write listener ever runs. |
| `GZipServletResponseWrapper.java` | `HttpServletResponseWrapper` that gzips `getOutputStream`/`getWriter`; throws `IllegalStateException` when the other accessor was already used. `setContentLength` is ignored on purpose. |
| `JsonInputStream.java` | `InputStream` that re-streams a Jackson JSON parse as JSON text (`read`). Writes field names between quotes without escaping, so a name with a quote produces invalid JSON. |
| `ServletUtils.java` | Static URL helpers: `getRelativeUrl`, `getBaseUrl`, `getRootUrl`, `getAbsoluteUrlForService`. `getRootUrl` calls literal `replace` (not `replaceAll`) with `REGEX_FIRST_SLASH` ("^/"), which is not matched as text, so a leading slash is kept. |
| `WebApplicationIndexServlet.java` | Servlet with `doGet`. Returns 304 when `If-None-Match` equals its per-instance `etag`. When the client accepts gzip, adds `Content-Encoding: gzip` before the resource lookup, so the 404 path also sends that header. |
| `WebApplicationIndexServletBundleTracker.java` | DS component registering the servlet on `HttpService` and bundle callbacks for `Web-ContextPath` bundles. Event property `modelName` carries the bundle symbolic name, not the model name. Contains `todo: JNG-3398`. |
| `WebApplicationRegistration.java` | Lombok `@Builder` value for one web application. `equals`/`hashCode` use `bundleSymbolicName` and `version`; `equals` dereferences this object's fields, so a null one that it reaches throws `NullPointerException`. |
