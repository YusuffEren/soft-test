# Risk Register & Feasibility Notes (`IT-09`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Owner:** Buğra (maintainer); each risk has its own owner below  
**Version:** 1.0 — last reviewed 2026-12-01 (end of Week 2, after PR #5 merge and PR #6 opening)  
**Source:** Initial register in [Proposal §4](01-proposal.md#4-feasibility-and-initial-risk-register) (`R-01..R-04`), extended with risks observed during Weeks 1–2.

> This is the living register. The proposal keeps the original baseline; changes are made here and logged in §5.

---

## 1. Scoring

| Scale | 1 | 2 | 3 |
| :--- | :--- | :--- | :--- |
| **Likelihood (L)** | Low: unlikely within the 6 weeks | Medium: could happen | High: expected, or already happening |
| **Impact (I)** | Low: minor rework, < ½ day | Medium: delays one work item or weakens one piece of evidence | High: blocks a graded deliverable or a checkpoint |

**Score = L × I** (1–9). **≥ 6** is reviewed every week, **3–4** at each checkpoint, **≤ 2** is watched.  
**Status:** `Open` · `Mitigating` (actions in progress) · `Mitigated` (actions done, still watched) · `Accepted` (known and tolerated, with a reason) · `Closed` (can no longer happen).

---

## 2. Risk Register

| ID | Category | Risk (cause → effect) | Owner | L | I | Score | Mitigation / contingency | Early-warning indicator | Status (Week 2 evidence) |
| :--- | :--- | :--- | :--- | :-: | :-: | :-: | :--- | :--- | :--- |
| **R-01** | Technical / Test | Time-dependent SLA tests run against the real clock → flaky results across time zones and runs | Yusuf | 1 | 3 | 3 | Inject `java.time.Clock` into every time-dependent service; tests use `Clock.fixed` in UTC. | Any `Instant.now()` / `LocalDateTime.now()` in `src/main`; a test that passes only on re-run | **Closed (`IT-26`).** `src/main` has no direct `now()` calls; `docs/testing/nfr-02-determinism.md` records **10/10 consecutive runs** (590 domain test executions, 0 failures) on a `UTC+03:00` Windows 11 host. |
| **R-02** | Scope | Complex UI, auth or integrations are added → TDD/CI evidence is delayed | Alper | 2 | 3 | 6 | Strict MVP boundary (Proposal §3); deferred items stay in Backlog; WIP limits reviewed weekly. | A PR touching a deferred feature; Week 3 cards spilling into Week 4 | **Mitigating.** No deferred feature started. The escalation Change Challenge (Week 3–4) is the next scope pressure point. |
| **R-03** | Delivery / DevOps | CI or Docker set up late → no pipeline, deployment or rollback evidence | Buğra | 1 | 3 | 3 | CI in Week 1 (done); Docker Compose + setup guide by Week 4; rollback rehearsal in Week 5. | No `Dockerfile` on `main` by the start of Week 4 | **Closed (`IT-25`).** CI green on every PR; Docker Compose + setup guide in `IT-22`; rollback rehearsal done (`docs/release/rollback-rehearsal.md`: `v1.0.0` → faulty `v1.1.0` → `v1.0.0` in 3 s, restore from backup in 10 s). |
| **R-04** | Process | Student schedules leave PRs waiting in `In Review` → long cycle time, blocked handoffs | Yusuf | 3 | 2 | 6 | WIP limit 2 in `In Review`; review within 24 h; reviewer named on the PR; smaller PRs (see R-08). | A PR open > 24 h without a review | **Occurred once.** PR #2 waited about 18 h for review (opened 2026-11-30 21:23 UTC, merged 2026-12-01 15:12 UTC). PRs #3–#5 were reviewed in under 30 min. See [Kanban Flow Metrics](kanban-flow-metrics.md). |
| **R-05** | Technical / Tooling | Team members build with different JDKs (CI uses 21, one local machine has 26) → "works on my machine" differences; JaCoCo 0.8.13 cannot instrument Java 26 classes | Buğra | 3 | 1 | 3 | Treat CI (JDK 21) as the reference build. Add `maven-enforcer-plugin` with a Java version rule, or document JDK 21 as required in the Week 4 setup guide. Upgrade JaCoCo when it supports newer JDKs. | JaCoCo "Unsupported class file major version" warnings; a test result that differs between local and CI | **Open.** Observed during `IT-16` and `IT-17`: local JDK 26 prints JaCoCo warnings for JDK-internal classes. Project coverage is still measured correctly (`--release 21`). |
| **R-06** | Technical / Data | Tickets and audit entries live in in-memory adapters → all data is lost on restart, and `SR-10` ("survives restarts") is not met | Alper (adapter, tests) / Buğra (PostgreSQL, Docker) | 1 | 3 | 3 | JPA/PostgreSQL adapters behind the existing `TicketRepository` and `AuditTrail` ports; H2 for integration tests; one transaction for ticket save + audit insert. | Persistence card not `In Progress` by the start of Week 4 | **Mitigating (Week 4).** JPA adapters on H2 done in `IT-21` (PR #10). `TicketRestartPersistenceTest` shows tickets and audit entries survive an application restart on a file database. **Mitigated (`IT-22`).** `TicketPersistencePostgresTest` re-runs all IT-21 integration tests on PostgreSQL 16 (Testcontainers). The Docker Compose stack (app + PostgreSQL) kept all tickets after `docker compose restart app` (author run, `docs/setup-guide.md` §9). Owner split as agreed in the PR #7 review. **Residual (`IT-25`):** the rollback rehearsal showed that `ddl-auto=update` logs a failed schema change only as a `WARN` (a `NOT NULL` column on a table with data). Covered for `v1.0.0` by the DB compatibility rules and backup step in `docs/release/rollback-rehearsal.md` §3–§4; Flyway with `ddl-auto=validate` proposed after `v1.0.0`. |
| **R-07** | Technical / Concurrency | Two status updates on the same ticket at the same time → lost update or corrupted state (Scenario 3) | Buğra | 2 | 2 | 4 | Now: per-ticket `synchronized` block in `TicketController`. With JPA: optimistic locking (`@Version`) and a `409` on conflict, plus an integration test. | Intermittent failures in concurrent tests; duplicate audit entries | **Mitigated (Week 4).** In `IT-21` (PR #10), `TicketEntity` has a `@Version` column, status changes run in one transaction, and a stale write returns `409 CONCURRENT_UPDATE`. The `synchronized` block was removed: it no longer protected anything once each request loads its own object. `TicketPersistenceIntegrationTest.concurrentUpdateOnTheSameTicketIsRejectedByTheVersionCheck` covers it. **`IT-22`:** the same test passes on PostgreSQL 16. Scenario 3 acceptance fires 2 concurrent resolves + 4 dashboard reads over HTTP: exactly one resolve succeeds, the other gets `409`, and exactly one audit row is added (stable in 5 repeated runs). Which `409` code the loser gets depends on timing, so `CONCURRENT_UPDATE` is not guaranteed to be hit end-to-end. |
| **R-08** | Process / Quality | Stacked branches and large PRs (PR #6: 24 files, ~1,070 lines) → shallow reviews, merge-order dependencies, harder defense | Buğra | 2 | 2 | 4 | Merge the base PR before branching where possible; split REST, TDD cycle and docs into separate PRs; reviewer checklist in each guide. | PR over ~500 changed lines; branch based on an unmerged branch | **Open.** `IT-16` and `IT-17` were both branched from unmerged PRs and merged cleanly, but PR #6 is large. |
| **R-09** | Security (scope) | No authentication: `actorId` / `actorRole` come from the request body → any caller can act as `MANAGER` | Alper | 3 | 2 | 6 | **Accepted for the MVP:** SSO/LDAP is out of scope (Proposal §3), and only synthetic users and data are used. Role and ownership rules are still enforced and tested (`NFR-03`). The REST boundary rejects a blank `actorId` (`OI-05`). Revisit if the app is ever exposed beyond local Docker. | Any real personal data or a non-local deployment | **Accepted.** Documented limitation; to be listed in the Week 6 "unresolved limitations". |
| **R-10** | Requirements / Grading | The Independent Requirements Review (Proposal §7, Week 2) has not happened yet → SRS evidence is incomplete | Alper | 3 | 3 | 9 | Book the instructor or a peer team now; record findings and revisions in `docs/srs.md` §10; do not fill the log before the review takes place. | §10 still "Pending" at the start of Week 3 | **Open.** `docs/srs.md` §10 is a placeholder (as of PR #5). This is the highest-priority process risk. |
| **R-11** | Requirements | Open conflicts and issues (`CONF-03`, `OI-01`, `OI-03`) are decided by the team instead of the simulated client → rework if the client disagrees | Yusuf | 2 | 2 | 4 | Confirm at the next simulated client checkpoint and log the outcome; keep decisions small and reversible. | A client finding that contradicts a logged decision | **Open.** `OI-01` and `OI-03` were decided for the dashboard in `IT-17`; `CONF-03` is still awaiting confirmation. |
| **R-12** | Performance | The dashboard scans every ticket in memory → `NFR-01` (≤ 200 ms for 1,000 tickets) may fail on PostgreSQL | Buğra | 2 | 2 | 4 | Use grouped `COUNT` queries in the JPA adapter; add a benchmark test with 1,000 synthetic tickets. | Benchmark over 200 ms | **Closed (`IT-25`).** `docs/testing/nfr-01-benchmark.md`: p95 7.6–9.0 ms at 1,000 tickets and 32.9 ms at 10,000 on PostgreSQL 16. Latency grows linearly, so grouped `COUNT` queries are not needed within the course scope. |
| **R-13** | Governance | `main` may not be protected (PR + passing CI required) → an untested commit reaches `main` | Alper / Yusuf | 1 | 3 | 3 | Repository owner checks *Settings → Branches* and enables "Require a pull request" and "Require status checks: `build-and-test`". | A direct push to `main`, or a merge before CI finishes | **Closed (`IT-26`).** Enabled on `main` via GitHub API (`PUT /repos/YusuffEren/soft-test/branches/main/protection`): requires 1 approving PR review and passing `build-and-test` status check (enforced for non-admins; force-pushes and branch deletion disabled). |
| **R-14** | Academic integrity | AI-assisted drafting is not logged, or a member cannot explain committed work → defense and grading risk | Each member | 1 | 3 | 3 | Log AI use (purpose, what was adopted, what was verified manually), as Proposal §7 requires. Each author re-runs and explains their own TDD cycles before Week 6. | AI usage log missing at Week 5; a member unable to walk through their own commits | **Mitigated (`IT-24..IT-26`).** All three members (Alper, Buğra, Yusuf) have recorded their AI tools, scope, and verification checks in `docs/ai-and-dependencies-log.md` §1.2; individual defense rehearsal remains for Week 6. |
| **R-15** | Test / Tooling | Docker-backed tests skip themselves when Docker is unreachable → a green build that never ran the PostgreSQL or acceptance tests. This happened with Testcontainers 1.20.6 against Docker Engine 29 (HTTP 400 from the Docker API) | Buğra | 2 | 3 | 6 | Testcontainers pinned to 1.21.4; the CI step "Verify Docker-backed tests ran" fails the build if any `*Postgres*` or `*AcceptanceTest` class was skipped. | `Skipped` > 0 in the Maven summary | **Mitigated (`IT-22`).** Found while writing the acceptance tests; the CI guard is new in PR (`IT-22`). |
| **R-16** | Operations | `/api/health` does not touch the database → a faulty release can report `UP` while every database-backed endpoint returns `500` (seen in the rollback rehearsal with `v1.1.0`) | Buğra | 2 | 3 | 6 | `scripts/smoke-check.sh` checks health, dashboard, create and read after every deploy and rollback (runbook in `docs/release/rollback-rehearsal.md` §4). | Smoke check fails while health is `UP` | **Mitigated (`IT-25`).** The smoke check passed on `v1.0.0` and failed on the faulty `v1.1.0` (exit 1). The health endpoint itself is unchanged in `v1.0.0`. |

---

## 3. Current Priorities (Score ≥ 6)

1. **R-10 (9), independent review:** schedule it this week.
2. **R-06 is now 3 (mitigated):** PostgreSQL and Docker Compose verified in `IT-22`. **R-03 and R-12 closed, R-16 mitigated** in `IT-25` (rollback rehearsal, `NFR-01` benchmark).
3. **R-04, R-09, R-13, R-14, R-02 (6):** keep the review turnaround under 24 h; record R-09 as an accepted limitation; have the owner check branch protection (R-13); start the AI usage log (R-14); watch scope around the escalation Change Challenge.

---

## 4. Feasibility Notes (Week 2 Update)

Updates the [Proposal §4 Feasibility Summary](01-proposal.md#feasibility-summary) with what Weeks 1–2 actually showed.

| Dimension | Proposal assumption | Week 2 evidence | Assessment |
| :--- | :--- | :--- | :--- |
| **Technical** | Java 21 + Spring Boot + Maven + JUnit 5 is workable for all three members | TDD #1–#5 merged and TDD #6 in PR #6, with every member owning at least one cycle; 61 tests; domain line coverage 98.3% (PR #6) | ✅ Feasible |
| **Time (6 weeks)** | 5 core capabilities with no external integrations fit | Ticket creation, lifecycle, reopen limit, SLA, audit recording, dashboard and REST API are done by the end of Week 2. Remaining: persistence, Docker, acceptance tests, rollback, Change Challenge | ✅ On track. Main time risks are R-06 and R-10 |
| **Data** | Synthetic seed data only | All tests use synthetic users (`student1`, `tech1`, `mgr1`) and no personal data | ✅ Feasible. Seed data set is due with Docker Compose (Week 4) |
| **Infrastructure / cost** | Local Docker, no cloud cost | GitHub Actions CI runs in about 30 s per PR at no cost; Docker not started | ✅ Feasible. Watch R-03 and R-05 |
| **Process** | Kanban with WIP limits fits a 3-person team | No WIP breaches; one long review wait (R-04) | ✅ Feasible. Review latency is the main bottleneck |

---

## 5. Review Log

| Date | Reviewer | Changes |
| :--- | :--- | :--- |
| 2026-11-30 | Team | Initial register `R-01..R-04` in the Proposal (`IT-01`). |
| 2026-12-01 | Buğra | `IT-09`: moved the register to this file; added scoring, indicators and statuses; reassessed `R-01..R-04` with Week 2 evidence; added `R-05..R-14`; added Week 2 feasibility notes. |
| 2026-12-02 | Alper | `IT-21`: `R-06` updated (JPA/H2 persistence done, PostgreSQL pending); `R-07` → Mitigated (optimistic locking with a test). `R-10` unchanged: the Independent Review has not taken place yet. |
| 2026-12-02 | Buğra | `IT-22`: `R-06` → Mitigated, score 9 → 3, owner split (Alper adapter/tests, Buğra PostgreSQL/Docker); `R-07` confirmed on PostgreSQL; new `R-15` (silently skipped Docker tests). |
| 2026-12-04 | Buğra | `IT-25`: `R-03` → Closed (rollback rehearsal); `R-12` → Closed (`NFR-01` benchmark, 1,000 and 10,000 tickets); `R-06` residual note (`ddl-auto=update` hides failed schema changes); new `R-16` (health check does not cover the database). |
| 2026-12-06 | Yusuf | `IT-26`: `R-01` → Closed (10 consecutive domain unit test runs on `UTC+03:00` host, `docs/testing/nfr-02-determinism.md`); `R-13` → Closed (`main` branch protection enabled requiring 1 PR approval + `build-and-test`); `R-14` → Mitigated (all 3 members completed `docs/ai-and-dependencies-log.md` §1.2). |
