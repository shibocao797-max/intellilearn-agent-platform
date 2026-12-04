# Infrastructure Test Gate Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Make required Redis and MySQL integration tests mandatory in pull-request CI.

**Architecture:** Existing CI services provide disposable databases; an explicit Surefire XML gate verifies the required suites actually ran.

**Tech Stack:** GitHub Actions, Python standard library, existing Maven Surefire reports.

**Spec:** `docs/superpowers/specs/2026-12-04-infrastructure-test-gates.md`

## Global Constraints

- Do not change production Java/frontend behavior, dependencies, existing databases, or deployment servers.
- Keep existing Java 17, Node 22, Python 3.12 and SQL initialization validation.
- Use synthetic credentials and disposable CI services in the workflow, with disposable loopback services for local acceptance. Never print credentials or payloads.
- Preserve unrelated working files and commit only this task's files.

### Task 1: Require Real Infrastructure Acceptance in CI

**Files:**
- Modify: `.github/workflows/ci.yml`
- Create: `scripts/ci/check-infrastructure-tests.py`
- Create: `scripts/ci/test_check_infrastructure_tests.py`
- Create: `docs/maintenance/infrastructure-test-gates.md`

**Interfaces:**
- Consumes: final workspace MySQL test class/env contract plus existing account/conversation integration test contracts.
- Produces: disposable MySQL/Redis environment wiring and a failing CI gate for missing, skipped or invalid required Surefire suites.

- [x] **Step 1: Write failing checker behavior tests.** Use temporary directories and synthetic XML, with the real checker logic. Cover valid reports, missing/malformed/mismatched reports, zero test cases, skipped cases, errors, failures and inconsistent declared/testcase results. Record a proper RED before implementation.
- [x] **Step 2: Implement the bounded explicit report gate and wire CI.** Use pathlib and ElementTree, six exact suite/module paths and no new dependency. Add a healthy disposable MySQL service with synthetic root credentials; export SESSION_TEST_MYSQL_*, WORKSPACE_TEST_MYSQL_*, SESSION_TEST_REDIS_PORT and existing conversation port. Call the checker immediately after Maven verification. Keep SQL initialization validation unchanged.
- [x] **Step 3: Verify the checker and workflow contract.** Run all scripts/ci unit tests, release-content validation and git diff --check. Inspect source test class annotations/environment names once the workspace task is committed. Root owns final full `mvn clean verify` with every required infrastructure variable, immediately followed by checker execution against the newly generated real reports; never claim that synthetic XML proves database behavior.
- [x] **Step 4: Document and commit.** Explain the required suites, disposable-root rationale, explicit no-skip rule, local environment flags and limitations. Write the task report with RED/GREEN evidence and self-review; commit only task files plus this spec and plan.

Implementer verification for Step 3 passed: 29 scripts/ci unit tests, release-content checks, diff whitespace checks and the six source environment contracts. Independent task review approved specification compliance and code quality with no findings. Root then completed a fresh `mvn clean verify` with all eight required environment variables: 318 tests across 26 suites, zero failures, errors or skips. The checker ran immediately after Maven and accepted all six newly generated real integration reports (76 tests total). Whole-branch review, final staged checks and exact-head CI remain publication gates.

After the whole-branch security-outcome correction and independent rereview, the final fresh reactor run passed 352 tests across the same 26 suites with no failures, errors or skips. The immediately following report gate accepted 110 actual infrastructure tests across all six suites. Exact-head hosted CI remains mandatory before merging.
