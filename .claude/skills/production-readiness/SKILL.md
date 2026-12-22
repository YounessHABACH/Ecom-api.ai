---
name: production-readiness
description: Audit this Spring Boot e-commerce API before a release and give a GO / NO-GO verdict with evidence. Covers build and tests, data integrity and business risks (transactions, N+1 queries, stock, orders, payments, schema migrations), and deployment and operations (container image, CI, health checks, shutdown, connection pool, logs, metrics). Report only, changes no code. Use it whenever the user asks if the project is ready for production, ready to ship, deploy, release or go live, or asks what is missing or what could break in production, even if they don't say "production readiness". Not for reviewing a single diff or for a security audit.
---

# Production readiness check

Answer one question: can this version be deployed, and if not, what blocks it?

## Ground rules

- **Report only.** Don't edit, create, commit or delete project files. The user decides what to fix. Build output in `target/` is fine.
- **Leave the environment alone.** Don't start or stop the app or containers, and don't write to the development database. Never run `db/schema.sql`: it starts with `DROP DATABASE`.
- **Evidence for every finding.** Cite a file and line, or a command and its output. For something missing, say where you looked. A finding the user can't check is noise.
- **Read the code as it is now.** Findings from earlier in the conversation may have been fixed since.
- **Don't guess a pass.** A check that couldn't run is `NOT CHECKED`, with the reason.

## 1. Set the scope

Record the branch, commit and uncommitted changes (`git status -sb`, `git log -1 --oneline`). Uncommitted changes matter: the audit covers the working copy, but a deployment ships a commit.

## 2. Build and tests

Tests use Testcontainers, so check `docker info` first. The default JDK may not be the project's Java 21, so set it:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw -B verify
```

If Docker is down, run the tests that don't need it and mark the database tests `NOT CHECKED`:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw -B test -Dtest='!*RepositoryTest,!*IntegrationTest,!EcomApiApplicationTests'
```

Keep the output in a temporary file outside the project and quote the real totals. Read the rest of the code while the build runs.

Then check:
- Skipped or disabled tests, which make a green build misleading.
- Controllers, service implementations and custom repository queries with no test. For the business rules in step 3, check that the failure cases are tested too.
- `openapi.yaml` against the controllers. `OpenApiSpecTest` compares them: confirm it ran, and read it to see what it does not compare.
- Snapshot, beta or milestone versions in `pom.xml`.

## 3. Data and business risks

Apply the criteria in these files, so the rules live in one place. Fold the results into this report instead of printing three separate ones:
- `.claude/commands/check-transactions.md`
- `.claude/commands/find-n-plus-one.md`
- `.claude/commands/verify-dto-coverage.md`

Two traps they don't mention:
- A class-level `@Transactional(readOnly = true)` doesn't cover a write. A write method without its own `@Transactional` can lose changes silently.
- A `@OneToOne(mappedBy = ...)` ignores `LAZY`, so loading a list of the owning entity runs one query per row even if nothing reads the field.

Then trace the main flows through the code, asking what happens under concurrency, on failure and as data grows:
- **Stock:** can two simultaneous orders oversell? Is stock restored exactly once on cancellation? Does an abandoned, unpaid order hold stock forever? Can another write, such as a full product update, overwrite the stock count with an old value?
- **Orders and payments:** can an order ship unpaid? Can two requests change the same order's status and overwrite each other? Are payment and order status kept consistent?
- **Retries:** does a repeated `POST /orders` create a second order?
- **Generated values:** can order numbers collide, and what does the client get if they do?
- **Schema:** do the entities, `db/schema.sql` and its constraints agree? Are the columns used in filters and sorts indexed? How does an existing database with real data receive a schema change?
- **Growth:** are lists paged with a maximum page size?

## 4. Deployment and operations

- **Packaging:** a reproducible container image, and a non-root user if there is a Dockerfile.
- **CI:** a pipeline that builds and tests every change.
- **Configuration per environment:** can the database host, port and pool be set without rebuilding? Environment variables such as `SPRING_DATASOURCE_URL` override any property, so a hard-coded `localhost` is a trap to document, not a blocker.
- **Health:** liveness and readiness probes available, with readiness reflecting the database.
- **Shutdown:** running requests finish before the process stops. Before reporting any missing property, check its default for the exact Spring Boot version in `pom.xml`: the local Maven repository often holds jars of several versions.
- **Connection pool:** size and timeouts chosen on purpose.
- **Observability:** logs usable by a log collector, request correlation, and metrics someone can scrape.
- **Recovery:** documented database backup, rollback and run instructions.

## 5. Rate the findings

| Severity | Meaning |
|---|---|
| BLOCKER | Would lose or corrupt data, charge or ship wrongly, or make deploying or upgrading impossible or unsafe |
| WARNING | Works at first, but will hurt under load, during an incident or as data grows |
| INFO | Worth improving, no real risk now |

Rate by what happens in production, not by how easy the fix is. If a rule could be a deliberate business choice, say so and ask instead of assuming a bug.

Verdict:
- **NO-GO:** at least one BLOCKER, including a failing build or test.
- **INCOMPLETE:** no BLOCKER, but the build, the tests or a whole section could not be checked.
- **GO WITH WARNINGS:** everything checked, only WARNINGs or INFOs.
- **GO:** everything checked, at most INFOs.

## 6. Report in the chat

Don't save a file. Merge findings with the same cause, and use this structure:

```markdown
# Production readiness: <VERDICT>
<One or two sentences: the main reason.>
Checked: <branch> at <commit>, <clean | N uncommitted files>

| Area | Result | Blockers | Warnings |
|---|---|---|---|
| Build and tests | <totals> | n | n |
| Data and business risks | ... | n | n |
| Deployment and operations | ... | n | n |

## Blockers
**1. <Problem in one line>** (<file:line or where you looked>)
What happens: <consequence in production>
Fix: <concrete change>

## Warnings
| # | Problem | Where | Fix |

## Info
<short bullets>

## Not checked
- Security and configuration (authentication, secrets, exposed endpoints) are outside this check. Run a separate security review before going live.
- <anything that could not run, and why>

## Fix first
<the 3 most valuable fixes, in order>
```

Always keep the security line, because a GO without it could be read as "safe to expose". If you happen to notice a serious security problem, mention it under "Not checked" without counting it in the verdict.

Leave out empty sections, except "Not checked". Summarise what passed in the table instead of listing it.
