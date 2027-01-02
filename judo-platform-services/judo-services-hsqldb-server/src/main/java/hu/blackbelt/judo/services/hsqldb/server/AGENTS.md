# AGENTS.md — `judo-platform-services/judo-services-hsqldb-server/src/main/java/hu/blackbelt/judo/services/hsqldb/server`

Embedded HSQLDB TCP server as an OSGi component, plus the log bridge it uses.

| File | Purpose |
| --- | --- |
| `HsqldbServer.java` | Component `HsqldbServer`: `start` runs an HSQLDB `Server` and creates an `org.ops4j.datasource` factory config with `dataSourceName`. `deactivate` deletes the configs of its `dataSourceName` tagged `.__created_by_hsqldb_server` and stops the server. Port defaults to 9001. |
| `LogStream.java` | `OutputStream` that sends bytes to a slf4j `Logger` at the given `Level`. `write(int)` converts each byte alone with the platform charset, so multi-byte UTF-8 text is garbled. Logs a record on each `\n` and on every `flush()`, even when the buffer is empty. |
