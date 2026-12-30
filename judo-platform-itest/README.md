# Postman Integration Test Runner

The Postman Integration Test Runner (itest runner) is a tool that builds ESM models written in Java with builders and runs Postman tests against them in a fully automated fashion. It handles the entire lifecycle: building models, starting Karaf, deploying models, running Newman tests, and collecting results.

## Requirements

The following tools must be installed (listed versions are tested; older versions may work):

| Tool | Version |
|------|---------|
| Python | 3.9+ |
| Java | 8+ |
| Maven | 3.6.0+ |
| Newman | 5.1.2+ |

### Keycloak Setup

Integration tests require Keycloak for authentication. The recommended approach is to run it via Docker:

```bash
docker run -d --name keycloak -p 10000:8080 \
  -e KEYCLOAK_USER=admin \
  -e KEYCLOAK_PASSWORD=judo \
  quay.io/keycloak/keycloak:12.0.1
```

Alternatively, use the provided `run-keycloak.sh` script. Additional Keycloak setup options are described in the Administrator Guide.

## Default Usage

When started without options, the itest runner discovers all ESM model builders in `src/test/java` with the `CRUD` prefix, builds them, and runs all matching Postman collections:

```bash
python3 postman-integration-test.py
```

## Test Execution Flow

```mermaid
sequenceDiagram
    participant Runner as itest runner
    participant Maven as Maven Build
    participant Karaf as Apache Karaf
    participant Newman as Newman

    Runner->>Maven: Build ESM model JARs
    Maven-->>Runner: Model artifacts in target/
    Runner->>Karaf: Unpack and start Karaf
    Karaf-->>Runner: Karaf ready on port 8181
    Runner->>Karaf: Deploy model bundles
    Karaf-->>Runner: Models deployed
    Runner->>Newman: Run Postman collections
    Newman->>Karaf: HTTP requests
    Karaf-->>Newman: HTTP responses
    Newman-->>Runner: Test results
    Runner->>Karaf: Shutdown
```

## Options

| Option | Description |
|--------|-------------|
| `-h`, `--help` | Get help |
| `-v`, `--version` | Check version of required executables |
| `-p`, `--port PORT` | Set Karaf port (default: 8181) |
| `-m`, `--model LIST` | Specify models as comma-separated names. Glob patterns work when tests are ignored (e.g. `CRUD*`) |
| `-n`, `--northwind` | Use the ESM Northwind model instead of built ESM models |
| `-B`, `--no-build` | Skip building models; use existing artifacts in `target/` |
| `-D`, `--no-deploy` | Skip deploying models; use already-deployed models |
| `-k`, `--keep-karaf` | Skip unpacking Karaf; reuse existing instance |
| `-ak`, `--artifact-karaf` | Unpack Karaf from a Maven artifact |
| `-T`, `--ignore-tests` | Skip Postman tests; start Karaf in foreground with full logging |
| `-f`, `--force-tests` | Run tests even if they are in the disabled list |
| `-K`, `--without-karaf` | Skip starting Karaf entirely |
| `-ti`, `--test-iterations N` | Number of iterations per Postman test (default: 1) |
| `-tt`, `--test-threads N` | Number of threads per Postman test (default: 1) |
| `-t`, `--threads N` | Number of threads for all Postman tests (not yet supported, see JNG-2264) |

> **Tip:** Abbreviated options can be combined: `-B -D` becomes `-BD`, and `-B -m MODEL` becomes `-Bm MODEL`.

> **Note:** Currently only HSQLDB is supported during testing. PostgreSQL support is planned.

## Examples

```bash
# Test a specific model
python3 postman-integration-test.py -m CRUD_Object

# Test multiple specific models
python3 postman-integration-test.py -m CRUD_Object,CRUD_Object_Attribute

# Test models matching a pattern (when tests are ignored)
python3 postman-integration-test.py -m CRUD_Special*

# Test the Northwind model
python3 postman-integration-test.py -n

# Build all models without starting Karaf or running tests
python3 postman-integration-test.py -TK

# Reuse previously built models and Karaf instance
python3 postman-integration-test.py -Bk
```

## Adding or Disabling Tests

### Project Structure

```mermaid
graph LR
    subgraph "Source"
        BUILDER["src/test/java/.../itest/<br/>CRUD_ModelName.java"]
    end
    subgraph "Test Collections"
        COLLECTION["itests/collections/<br/>CRUD_ModelName.postman_collection.json"]
    end
    subgraph "Reports"
        REPORT["itests/reports/"]
    end

    BUILDER -->|"ITest.build()"| MODEL["target/<br/>CRUD_ModelName model"]
    MODEL -->|deploy| KARAF["Karaf"]
    COLLECTION -->|"Newman"| KARAF
    KARAF -->|results| REPORT
```

Model builders, models, and their Postman collections share the same name. For example:
- `CRUD_Test.java` (builder)
- `CRUD_Test` (model name)
- `CRUD_Test.postman_collection.json` (test collection)

### Adding a New Test

1. Create a model builder class `CRUD_YourModelName.java` in `src/test/java/hu/blackbelt/runtime/judo/platform/itest/`
2. The test method must call `ITest.build(...)` to build the model and run the Tatami transformation
3. Create a Postman collection `CRUD_YourModelName.postman_collection.json` in `itests/collections/`

### Disabling a Test

Two approaches:

1. **Skip model saving:** Call `ITest.build(...)` with `saveModel` set to `false`. The model will still be validated but won't be deployed.
2. **Add to disabled list:** Add the model name to the `disabled_itests` list in `postman-integration-test.py`. The model will be deployed but tests will be skipped (unless `-f` is used).

## Known Limitations

1. `CRUD_Special_TimestampPaging` cannot be run with more than one iteration or thread because test cases depend on instance creation order and count.
2. The Northwind itest (`-n` option) cannot be run with multiple threads due to inconsistent results.

## References

- [Postman Test Script Examples](https://learning.postman.com/docs/writing-scripts/script-references/test-examples/)

## Without Karaf

`standalone-integration-test.py` runs the Northwind collection on the distribution of `judo-platform-standalone`. It takes all artifacts of one version from the local repository or Nexus, and uses the embedded database. It needs Java 21 and Newman.

```bash
export JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL=http://localhost:10000/auth
python3 standalone-integration-test.py -pv <version> -p 8181
```

The log of the application is `standalone/target/application.log`.
