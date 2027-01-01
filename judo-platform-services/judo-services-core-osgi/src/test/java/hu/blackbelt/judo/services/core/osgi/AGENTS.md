# AGENTS.md — `judo-services-core-osgi/src/test/.../core/osgi`

| File | Purpose |
|---|---|
| `TrackerBasedComponentActivatorTest.java` | Models and configurators in any order and at the same time: each pair set up once, late configurator gets its custom services, nothing else created again; model replaced under the same name. `ConfigurationAdmin` is a Mockito stub. Does not cover `policy = DYNAMIC` of the reference. See change: JNG-6575. |
