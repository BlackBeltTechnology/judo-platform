# AGENTS.md — `judo-platform-services/judo-services-simple-function-dispatcher/src/test/java/simple/package1/class1`

Test `Function` implementations for package `simple.package1.class1`, used by the dispatcher test.

| File | Purpose |
| --- | --- |
| `Operation1.java` | Test `Function<Payload, Payload>` class `Operation1`. `apply` ignores its input and returns a payload with `key=op1`. |
| `Operation3.java` | Test `Function<Payload, Payload>` class `Operation3`. `apply` ignores its input and returns a payload with `key=op3`. |
| `OperationNotPresented.java` | Test `Function` whose name matches no operation in the test resource sets. `apply` returns `null`. The dispatcher test binds it and expects no mapping. |
