## Tasks for judo-platform

Part of feature: **karaf45-jakarta-runtime**

# judo-platform (rank 10)

Change `karaf45-jakarta-runtime`. Build and test on JDK 21.

- [x] `openspec/changes/archive/2026-12-30-karaf45-jakarta-spike/patches/judo-platform.patch` in the superproject shows the way for the parts that the trial converted; it is not production code. Parts added since then (`judo-platform-standalone`, Excel export) are not in it
- [x] Pax Web `HttpService` of the Jakarta packages, Felix health check core 2.3.0 with `org.osgi.service.condition`, web console plugin 2.2.0, general checks 3.0.8; logging configuration for Karaf 4.5; the bundle list of `PlatformTemplatedConfigSetTest` (finding F12)
- [x] Spring stays on 5.3: `spring-legacy` 4.4.8 without its `<repository>` lines, see how `osgi-email` does it on the same feature branch (finding F14)
  Done: `judo-platform-karaf-features` attaches the filtered file with the classifier `features-spring-legacy`, because the offline distributions and the Karaf tests need it too.
- [x] Word to PDF report of Northwind (finding F13): docx4j 8.3.14 does not find `javax.xml.bind` in Karaf 4.5 (`NoClassDefFoundError: javax/xml/bind/ValidationEventHandler`). The feature is `xdocreport-converter-docx-docx4j` of `karaf-features`. If the fix belongs into `karaf-features`, leave this task unticked and write down exactly what has to change there
  `karaf-features` had to change, done on the same feature branch. There were two causes:
  1. Fixed here: `etc/jre.properties` of Karaf 4.5.1 still lists `javax.xml.bind`, so docx4j was connected to the empty system bundle. Both offline distributions now remove these lines.
  2. Fixed in `karaf-features/karaf-features-xdocreport/src/main/feature/feature.xml`. Both changes are needed:
     - Feature `xdocreport-jaxb4`: replace `mvn:org.apache.servicemix.specs/org.apache.servicemix.specs.jaxb-api-2.3/2.3_2` with `mvn:jakarta.xml.bind/jakarta.xml.bind-api/2.3.3` (it still has the `javax` packages). The ServiceMix jar is broken: its `ContextFinder` calls `ServiceLoaderUtil.lookupUsingOSGiServiceLoader`, which the jar does not contain (`NoSuchMethodError`). `jackson-jaxrs` in `karaf-features-jackson` uses the same jar.
     - Feature `xdocreport-converter-docx-docx4j`: replace `mvn:hu.blackbelt.bundles.docx4j/org.docx4j/8.3.14_1` with `wrap:mvn:hu.blackbelt.bundles.docx4j/org.docx4j/8.3.14_1$overwrite=merge&amp;DynamicImport-Package=com.sun.xml.bind.v2`. Otherwise docx4j does not find `com.sun.xml.bind.v2.ContextFactory`.
  Checked with a changed copy of this file in the unpacked Karaf: Northwind passes with 209 of 209 checks (207 were counted while this script stopped at the error). With only the first change it fails.
  Without Karaf the report works: `judo-platform-itest/standalone` adds `com.sun.xml.bind:jaxb-impl:2.3.9`, because the archive now has the Jakarta JAXB. A real application with docx4j needs the same: a point for the migration guide.
- [x] `judo-platform-standalone` moves to Jakarta with the Guice modules of `judo-runtime-core` 2.0.0 (CXF 4, Jetty 12 EE 10); all its tests pass
  65 tests pass. The Postman tests of Northwind on the archive (`standalone-integration-test.py`) pass too, 209 of 209 checks.
- [x] The same tests run as before: no test removed, disabled or weakened
- [x] Run `python openspec/changes/karaf45-jakarta-runtime/convert-jakarta.py <module>` from the superproject, in a commit of its own (design D2, D3)
  The script was run first, but the agent does not commit, so its changes are not in a commit of their own.
- [x] Fix what is not mechanical: `Import-Package` ranges, SCR descriptors, library versions, changed APIs
- [x] Platform starts with no unresolved bundle; copy harness glue from an existing `PaxExam` test in `judo-platform-itest` (test-plan #TP-1)
  `PlatformStartKarafTest`, 3 tests. The module is only built with `-P itest`, as before; all 12 tests pass there.
- [x] Northwind Postman tests pass (test-plan #TP-2). Run them with `CI=1 JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL=http://localhost:18080/auth python3 judo-platform-itest/postman-integration-test.py -n -B -pv <built version> -p 18181` after the build; Keycloak runs on that port already, do not start or stop it. 207 checks. A start sometimes stalls without an error (JNG-6526, also before this change): stop Karaf and repeat, and note how often. Stop every Karaf you started
  With the change in `karaf-features`: all checks pass in 2 of 2 runs on JDK 21 and 2 of 2 on JDK 25, and all 38 CRUD collections on both. 13 starts of Karaf, none stalled.
- [x] Set `<revision>` in `pom.xml` from 2.0.1 to 3.0.0, keep a `-SNAPSHOT` suffix if there is one (design D5)
- [x] Take the CXF features from `apache-cxf-features` of `karaf-features` instead of `org.apache.cxf.karaf` (design D10)
- [x] The module build passes, with the command from the agent prompt
  138 tests.

