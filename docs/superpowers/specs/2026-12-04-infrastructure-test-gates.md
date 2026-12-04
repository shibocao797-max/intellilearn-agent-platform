# Required Infrastructure Test Gates

## Goal

The pull-request workflow must execute the account-session and workspace concurrency integration suites against disposable Redis and MySQL services. A green build with these suites skipped does not satisfy the release gate.

## Constraints

- Keep the existing Java 17, Node 22, Python 3.12 workflow and its SQL initialization validation.
- Provision only disposable GitHub Actions services in the workflow; use disposable loopback services for local acceptance. Use synthetic test credentials in both environments. Do not connect to a deployment server, migrate an existing database, or add production infrastructure.
- Do not add package dependencies or change production application behavior. Keep engineering artifacts in English.
- Preserve the tests' existing isolated-schema cleanup. Redis integration tests use the already-present Redis service.

## Required Behavior

Add an independent MySQL service with a health check, a host-published port, and a synthetic root account allowed to create and remove the UUID test schemas. Export both SESSION_TEST_MYSQL_* and WORKSPACE_TEST_MYSQL_* to the backend verification step. Export SESSION_TEST_REDIS_PORT alongside the existing CONVERSATION_TEST_REDIS_PORT. The separate SQL initialization script continues to own and remove its own container.

After successful Maven verification, a small standard-library Python checker must parse the exact Surefire XML reports for these suites:

- com.ruoyi.framework.config.ConversationServiceRedisIntegrationTest
- com.ruoyi.framework.web.service.LoginSnapshotRedisIntegrationTest
- com.ruoyi.framework.web.service.TokenSessionRedisIntegrationTest
- com.ruoyi.framework.web.service.SecurityMutationBoundaryRedisIntegrationTest
- com.ruoyi.web.controller.system.ProfileSecurityMysqlIntegrationTest
- com.ruoyi.web.controller.system.WorkspaceConflictMysqlIntegrationTest

Fail if any report is missing, malformed, belongs to a different suite, contains zero test cases, contains skipped cases, or reports failures/errors. Read each suite from its known module path instead of discovering a matching stale or unrelated file. Emit concise suite counts without credentials or test payloads. The workflow must invoke the checker with all required suites after Maven; a helper that is never invoked does not satisfy this requirement.

## Acceptance

Checker tests cover a complete successful set, a missing report, malformed XML, a mismatched suite, zero cases, skipped cases, failures and errors. Validate both declared counters and actual testcase markers so inconsistent reports fail closed. Existing release-content checker tests, SQL checks, both frontend tests/builds and backend verification remain enabled. Generate fresh final local reports with one `mvn clean verify` using every required infrastructure variable, then immediately run the checker against those reports. Do not add timestamp heuristics to the checker. Require the exact pull-request head to pass CI before merging.
