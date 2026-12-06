# Master Evidence Index (`docs/evidence-index.md`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Team:** Yusuf, Alper, Buğra | **Methodology:** Kanban (3-person team)  
**Repository:** https://github.com/YusuffEren/soft-test  
**Final Assessment Release Tag:** [`v1.0.0`](https://github.com/YusuffEren/soft-test/releases/tag/v1.0.0): annotated tag on `main` at `3391127` (PR #15 merge), CI run `47645684200` green. Application code (`src/`, `pom.xml`, `Dockerfile`) is identical to the release candidate rehearsed in `docs/release/rollback-rehearsal.md` (`12a6e42`).

---

## 1. Process Management & Kanban Evidence (25%)
* **Project Proposal & Scope:** [`docs/01-proposal.md`](01-proposal.md)
* **Kanban Board Policies, WIP Limits & Definition of Done:** [`docs/02-kanban-board-and-week1-tasks.md`](02-kanban-board-and-week1-tasks.md)
* **Flow Metrics, Bottleneck Analysis & Process Improvement #1:** [`docs/kanban-flow-metrics.md`](kanban-flow-metrics.md)
* **Process Improvement #2 (CI fails when Docker-backed tests are skipped, `IT-24`):** [`docs/kanban-flow-metrics.md`](kanban-flow-metrics.md) §5
* **Responsible AI Usage & Dependency/License Log (`IT-24`):** [`docs/ai-and-dependencies-log.md`](ai-and-dependencies-log.md)
* **Risk Register & Feasibility Notes (`R-01..R-15`):** [`docs/risk-register.md`](risk-register.md)
* **Week 3 Integrated Progress Report:** [`docs/06-week3-progress-report.md`](06-week3-progress-report.md)
* **Final Project Report:** [`docs/07-final-report.md`](07-final-report.md)
* **Individual Turn-by-Turn Guides & Contribution Trails:**
  * [`docs/guides/01-yusuf-guide.md`](guides/01-yusuf-guide.md)
  * [`docs/guides/02-alper-guide.md`](guides/02-alper-guide.md)
  * [`docs/guides/03-bugra-guide.md`](guides/03-bugra-guide.md)

## 2. Requirements Engineering & UML Modeling (15%)
* **Elicitation Notes (2 Techniques — Interview + Synthetic Document Analysis):** [`docs/elicitation-notes.md`](elicitation-notes.md)
* **Requirements Baseline (6 User, 12 System, 4 Measurable NFRs, 2 Conflicts):** [`docs/03-requirements-baseline.md`](03-requirements-baseline.md)
* **2 Form-Based Specifications & 13-Rule Decision Table:** [`docs/04-specifications-and-decision-table.md`](04-specifications-and-decision-table.md)
* **3 Detailed Scenarios & Given–When–Then Acceptance Criteria:** [`docs/05-scenarios-and-acceptance-criteria.md`](05-scenarios-and-acceptance-criteria.md)
* **Software Requirements Specification (SRS v1.2 + Traceability Matrix):** [`docs/srs.md`](srs.md)
* **Requirements Change Log (`CR-01` Escalation Policy & `CR-02` Input Length Bounds):** [`docs/change-log.md`](change-log.md)
* **UML Models (All 5 Required Diagrams):**
  * Use Case & State Diagrams: [`docs/uml/use-case-and-state-diagrams.md`](uml/use-case-and-state-diagrams.md)
  * Core Domain Class Diagram (v1.1): [`docs/uml/class-diagram.md`](uml/class-diagram.md)
  * Sequence Diagrams (Normal + Failure Paths): [`docs/uml/sequence-diagrams.md`](uml/sequence-diagrams.md)

## 3. Test-Driven Development (TDD) & Testing Evidence (25%)
* **6 Representative Attributable TDD Cycles (2 per member, exceeding `max(5, 3) = 5`):**
  1. **TDD #1 (`IT-10`, Yusuf):** Ticket Creation & Validation — [`docs/tdd/tdd-01-ticket-validation.md`](tdd/tdd-01-ticket-validation.md) (`6fec117` → `ece9695` → `2b961dc`)
  2. **TDD #2 (`IT-13`, Alper):** State Machine & Role Permissions — [`docs/tdd/tdd-02-state-machine.md`](tdd/tdd-02-state-machine.md) (`f79d11c` → `58a4e7e` → `d1c04d5`)
  3. **TDD #3 (`IT-16`, Buğra):** Ticket Reopening Limit — [`docs/tdd/tdd-03-reopen-limit.md`](tdd/tdd-03-reopen-limit.md) (`8c7c9b6` → `2c163f0` → `b986f56`)
  4. **TDD #4 (`IT-19`, Yusuf):** Deterministic UTC SLA Evaluation — [`docs/tdd/tdd-04-sla-deadline.md`](tdd/tdd-04-sla-deadline.md) (`8f29094` → `9e4310d` → `e5e4830`)
  5. **TDD #5 (`IT-14`, Alper):** Immutable Transition Audit Trail — [`docs/tdd/tdd-05-audit-trail.md`](tdd/tdd-05-audit-trail.md) (`acd749f` → `5496e4d` → `26662de`)
  6. **TDD #6 (`IT-17`, Buğra):** Service Dashboard & Filtering — [`docs/tdd/tdd-06-dashboard.md`](tdd/tdd-06-dashboard.md) (`e774835` → `aee24a8` → `fa58cc8`)
  * *Bonus TDD Defect Fix (`IT-22`, Buğra):* `InputLengthLimitTest` (`ee89cdd` RED → `250a5bc` GREEN)
* **Integration Tests (≥ 3 required):** `TicketPersistenceIntegrationTest` (3), `TicketRestartPersistenceTest` (1), `TicketPersistencePostgresTest` (PostgreSQL 16)
* **Acceptance Tests (≥ 3 required):** `Scenario1NormalLifecycleAcceptanceTest`, `Scenario2UnauthorizedAndInvalidTransitionAcceptanceTest`, `Scenario3BoundariesAndConcurrencyAcceptanceTest`
* **Controlled Fault Injection Experiment:** [`docs/testing/fault-injection.md`](testing/fault-injection.md)
* **`NFR-02` Determinism Check (10 Consecutive Runs on `UTC+03:00` Host):** [`docs/testing/nfr-02-determinism.md`](testing/nfr-02-determinism.md)
* **Coverage Report:** Enforced ≥ 80% domain line coverage via `jacoco:check` (`OR-02`); current domain line coverage **98.8% (247/250)**, **90/90 tests passing**.

## 4. Continuous Integration, Git Collaboration & Delivery (15% + 10% + 5%)
* **Pipeline as Code:** [`.github/workflows/ci.yml`](../.github/workflows/ci.yml)
* **GitHub Actions Run History:** https://github.com/YusuffEren/soft-test/actions
* **Controlled CI Failure & Fix Evidence:** [`docs/ci-evidence.md`](ci-evidence.md) (Run `46692442444` fail → Run `46692505424` pass)
* **Pull Requests & Peer Reviews:** https://github.com/YusuffEren/soft-test/pulls?q=is%3Apr+is%3Aclosed (PRs #1–#16 merged with `--merge`, preserving full TDD history; `main` branch protection requires 1 PR approval + `build-and-test`, enforced for non-admins)
* **Packaging & Setup Guide:** [`Dockerfile`](../Dockerfile), [`docker-compose.yml`](../docker-compose.yml), [`docs/setup-guide.md`](setup-guide.md)
* **Defect Learning (4 Real Defects):** [`docs/defect-log.md`](defect-log.md)
* **Client Acceptance & Limitations:** [`docs/client-acceptance.md`](client-acceptance.md)
* **Rollback & Recovery Rehearsal:** [`docs/release/rollback-rehearsal.md`](release/rollback-rehearsal.md) (`v1.0.0` → faulty `v1.1.0` → `v1.0.0` in 3 s; restore from backup in 10 s; [`scripts/smoke-check.sh`](../scripts/smoke-check.sh))
* **`NFR-01` Benchmark:** [`docs/testing/nfr-01-benchmark.md`](testing/nfr-01-benchmark.md) (p95 7.6–9.0 ms for 1,000 tickets, limit 200 ms; [`scripts/benchmark-dashboard.py`](../scripts/benchmark-dashboard.py))
