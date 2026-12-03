# Contributing

## Scope and Language

Default application UI to Simplified Chinese using explicit locale lookups and the reviewed `edu-ai-vue3/src/locales/zh-CN.json` and `ruoyi-ui/src/locales/zh-CN.json` resources. Locale resources contain English source-message keys and actual Chinese string values. Keep model instructions, source comments, README files, developer documentation, SQL seed content, issue and pull request text, commit messages, release notes, and GitHub project metadata in English. Do not translate stable identifiers, permission strings, API field names, or enum codes as part of a prose change. Preserve multilingual input and existing spreadsheet/data compatibility. Add a narrowly reviewed exact path and line entry to `scripts/ci/english-compatibility.json` for any required encoded compatibility literal; never encode UI prose to bypass the language check. Locale resources still pass credential and private-file checks.

## Development Workflow

1. Fetch the current remote state and inspect local changes before editing.
2. Use a focused branch and keep changes scoped to the reported issue.
3. For a behavior fix, add a failing regression test, observe the failure, implement the fix, and rerun the relevant tests.
4. Run the repository checks, backend verification, and affected frontend builds described in the README.
5. Review the staged diff and stage explicit paths. Do not use `git add .` in a workspace containing private files.
6. Open an English pull request describing the behavior change, verification performed, limitations, and any database/deployment impact.

Tests must cover user ownership and failure handling when those contracts are affected. A mocked unit test does not replace a necessary real Redis, MySQL, browser, or model-provider acceptance test.

## Data and Secrets

Only synthetic, reviewed seed data belongs in `sql/`. Never include real learner conversations, account details, uploads, local credentials, database dumps, or production logs. Environment-specific files must remain ignored. Public frontend configuration must never contain a secret.

Changes to seed text apply to new installations only unless accompanied by a separately reviewed migration. Do not reset a user's database to update display language.

## Compatibility and Attribution

Preserve schema identifiers, seed IDs, routes, permissions, and stable API fields unless the change explicitly includes a compatible migration. Retain upstream license notices. Document remaining work honestly; do not describe a successful build as a completed runtime or security audit.
