# judo-platform-standalone/src/main/distribution

Content of `judo-platform-standalone-<version>-distribution.tar.gz` (`src/main/assembly/distribution.xml` adds `lib/`). `README.md` here is for administrators, inside archive. See change: standalone-guice-runtime.

| File | Purpose |
|---|---|
| `.dockerignore` | Keeps `Dockerfile` and README files out of the Docker build context. |
| `Dockerfile` | Image of an application: built in unpacked archive after jars were copied to `app`. JRE 21, fonts for reports, user 1000, `HOME=/tmp` (docx4j writes temporary fonts there), read-only root works with tmpfs `/tmp`. Layer per part. |
| `README.md` | Start, settings, Docker. |
| `app/README.txt` | Keeps empty `app` in archive. |
| `bin/judo` | `exec java`, so SIGTERM reaches it. Class path sorted, `lib` before `app`: `lib/*` has order of file system and some libraries share classes. Defaults before `JAVA_OPTS`, `EXTRA_JAVA_OPTS`. Opens 4 packages of `java.base` as Karaf: Handlebars of ParkHere reads `List.of()` by reflection (JNG-6581). Tested by `StartScriptTest`. |
| `etc/judo.properties` | Optional settings, commented. |
| `etc/logback.xml` | Standard output, columns of `karaf.log`. `JUDO_LOG_LEVEL`. `metrics` off, Karaf writes it to its own file. |
