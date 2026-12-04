# Required Infrastructure Test Gates

## CI Contract

The backend verification step enables the required Redis and MySQL suites, runs Maven, and immediately executes `python scripts/ci/check-infrastructure-tests.py`. Maven success alone does not satisfy this gate. Every required suite must contain at least one executed test case and zero skipped cases, failures, or errors.

The checker reads only these exact module reports under `target/surefire-reports/`:

| Module | Surefire report |
| --- | --- |
| `ruoyi-framework` | `TEST-com.ruoyi.framework.config.ConversationServiceRedisIntegrationTest.xml` |
| `ruoyi-framework` | `TEST-com.ruoyi.framework.web.service.LoginSnapshotRedisIntegrationTest.xml` |
| `ruoyi-framework` | `TEST-com.ruoyi.framework.web.service.TokenSessionRedisIntegrationTest.xml` |
| `ruoyi-framework` | `TEST-com.ruoyi.framework.web.service.SecurityMutationBoundaryRedisIntegrationTest.xml` |
| `ruoyi-admin` | `TEST-com.ruoyi.web.controller.system.ProfileSecurityMysqlIntegrationTest.xml` |
| `ruoyi-admin` | `TEST-com.ruoyi.web.controller.system.WorkspaceConflictMysqlIntegrationTest.xml` |

Missing, unreadable, malformed, or mismatched reports fail the gate. Declared `tests`, `failures`, `errors`, and `skipped` counters must be present nonnegative integers and agree with the actual testcase nodes and status markers. Testcase class names must match their required suite. Output contains only the required suite names, concise counts, and controlled failure categories; report payloads and credentials are not printed.

## Disposable Services

CI provides its existing Redis service and a separate healthy MySQL 8.0 service with a host-published port. Both MySQL suites connect through loopback and create and remove UUID-named schemas. They therefore use a synthetic root account with schema creation and removal privileges. `MYSQL_ROOT_HOST=%` allows the CI runner's published-port connection. These privileges and the synthetic password apply only to the disposable service and are not application deployment settings.

The SQL initialization validation remains an independent step. `scripts/ci/validate-mysql-init.sh` owns and removes its own container, validates initialization and compatibility changes, and is not replaced by the integration-test MySQL service. Existing SQL manifest and Compose validation, release-content checks, frontend tests/builds, Java 17, Node 22, and Python 3.12 remain enabled.

## Local Acceptance

Select disposable loopback Redis and MySQL services using synthetic credentials before running this example. The example ports and password must match those services. Never point these suites at a deployment service or an existing database. The existing suites retain their isolated-schema cleanup.

```powershell
$env:CONVERSATION_TEST_REDIS_PORT = "16379"
$env:SESSION_TEST_REDIS_PORT = "16379"
$env:SESSION_TEST_MYSQL_PORT = "13306"
$env:SESSION_TEST_MYSQL_USER = "root"
$env:SESSION_TEST_MYSQL_PASSWORD = "disposable-test-root"
$env:WORKSPACE_TEST_MYSQL_PORT = "13306"
$env:WORKSPACE_TEST_MYSQL_USER = "root"
$env:WORKSPACE_TEST_MYSQL_PASSWORD = $env:SESSION_TEST_MYSQL_PASSWORD
mvn --batch-mode clean verify
if ($LASTEXITCODE -ne 0) { throw "Backend verification failed." }
python scripts/ci/check-infrastructure-tests.py
if ($LASTEXITCODE -ne 0) { throw "Infrastructure test gate failed." }
```

Run the checker immediately after that successful clean verification. It deliberately uses exact paths rather than report discovery or timestamp heuristics; old reports at the correct paths are not proof of a fresh run. `--root <repository-root>` supports an explicit report root and is used by the checker tests with temporary synthetic reports. There is no option to omit a required suite.

## Evidence And Limits

`python -m unittest discover -s scripts/ci -p "test_*.py"` exercises the real checker process against synthetic XML. It proves the report gate's behavior, including inconsistent counters and hidden status markers, rather than Redis or MySQL behavior. Real infrastructure acceptance requires the fresh Maven reports and the immediate checker result. Stop and remove disposable local services after acceptance.

These gates do not establish deployed authentication, browser behavior, production capacity, or provider availability. Require the exact pull-request head to pass the complete CI workflow before merging.
