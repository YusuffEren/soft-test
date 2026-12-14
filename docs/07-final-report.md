# Final Project Report — `soft-test` (`v1.0.0`)

**Course:** Software Engineering Semester Project — Process Management, Requirements Engineering, and DevOps  
**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Team:** Yusuf, Alper, Buğra | **Methodology:** Kanban (3-person team)  
**Repository:** https://github.com/YusuffEren/soft-test | **Release:** [`v1.0.0`](https://github.com/YusuffEren/soft-test/releases/tag/v1.0.0) (`3391127`) | **Evidence Index:** [`docs/evidence-index.md`](evidence-index.md)

---

## 1. Product Scope & Delivered MVP
`soft-test` delivers a focused, rule-enforced University IT Help Desk backend and operational test stack covering 5 core capabilities:
1. **Ticket Creation & Validation (`SR-01`, `SR-02` v1.1):** Creates tickets with validated title, description, category, priority, requester ID, initial `OPEN` status, `reopenCount = 0`, and UTC SLA deadline.
2. **Manager Assignment (`SR-03`):** Enforces `MANAGER`-only assignment of `OPEN` tickets to technicians.
3. **Controlled State Machine, Permissions & Reopening Limit (`SR-04..SR-07`):** Enforces valid lifecycle transitions, role/owner/assignee checks, mandatory resolution notes (10–1,000 chars), and `reopenCount < 2`.
4. **Deterministic UTC SLA & Priority-Based Escalation (`SR-08`, `SR-09` v1.1):** Uses an injected microsecond-precision UTC `Clock` and `CR-01` priority escalation (`CRITICAL` immediate on overdue; `HIGH` at +60m overdue; `MEDIUM`/`LOW` never auto-escalated).
5. **Audit Trail, Dashboard & Operability (`SR-10`, `SR-11` v1.1, `SR-12` v1.1):** Persists tickets and immutable transition audit entries in PostgreSQL 16 (with `@Version` optimistic locking), exposes filterable dashboard counts (including `overdueCount` and `escalatedCount`), and provides `/api/health`.

---

## 2. Key Architectural & Process Decisions
1. **Hexagonal Domain Isolation (`domain` vs. `persistence` vs. `api`):** Pure Java domain rules (`Ticket`, `TicketFactory`, `TicketLifecycleService`, `SlaEvaluationService`, `ServiceDashboardService`) have zero Spring/JPA annotations and depend on ports (`TicketRepository`, `AuditTrail`, `Clock`). This enabled fast, deterministic TDD and a clean swap from in-memory adapters to JPA/PostgreSQL in Week 4 (`IT-21`, `IT-22`) without rewriting domain logic.
2. **Kanban Over Scrum for a 3-Person Team:** Selected Kanban per course team-size rules (3–5 students) with explicit WIP limits (`Ready: 4`, `In Progress: 3`, `In Review: 2`), cycle-time tracking, and cross-review rotation (`Yusuf → Alper → Buğra → Yusuf`).
3. **Preserving Merge Commits (No Squash):** All PRs were merged using merge commits so every `[RED]`, `[GREEN]`, and `[REFACTOR]` commit remains directly attributable in Git history.

---

## 3. Requirement Changes & Deviations from Initial Plan
* **`CR-01` (Priority-Based Escalation Policy — PR #9):** Modified `SR-09` and `SR-11` from v1.0 to v1.1 with updated domain logic, API fields (`escalated`, `escalatedCount`), and 5 new boundary tests (`docs/change-log.md`).
* **`CR-02` (Domain Input Length Bounds & Safe Persistence Errors — PR #11):** Emerged genuinely from PR #10 persistence review (`DEF-01`); added `InputLimits` (`note <= 1000`, `userId <= 255`) and `DataIntegrityViolationException` → `400 VALIDATION_ERROR` mapping via TDD (`ee89cdd` → `250a5bc`).
* **Repository Rename Deviation:** Renamed repository and Maven artifact from `softEng` / `it-helpdesk` to `soft-test` early in Week 1 (`b7dcb60`), updating `pom.xml`, `HealthController`, tests, and docs cleanly.

---

## 4. Testing, Coverage, CI & Defect Learning Outcomes
* **Test Suite:** **90/90 tests passing, 0 skipped** (unit TDD tests across 6 cycles + 1 bonus defect-fix TDD cycle, 4 JPA/H2 integration tests, PostgreSQL 16 Testcontainers integration tests, and 3 HTTP acceptance tests covering Scenarios 1–3 and concurrency; plus 10/10 consecutive `NFR-02` runs on a `UTC+03:00` host).
* **Coverage & Fault Injection:** Domain line coverage **98.8% (247/250)**, enforced automatically at ≥ 80% by `jacoco:check` (`OR-02`). Fault injection on `SR-07` (`>=` → `>`) was caught by 6 tests (`docs/testing/fault-injection.md`).
* **CI & Defect Learning:** Recorded 1 controlled CI failure/fix (`docs/ci-evidence.md`) and 4 genuine defects (`DEF-01`..`DEF-04` in `docs/defect-log.md`), directly producing a requirement update (`CR-02`), microsecond clock standardization, a new CI guard step (`Verify Docker-backed tests ran`), and LF line endings for `mvnw` found by the Windows `NFR-04` setup trial.

---

## 5. Team Contribution Summary (Defensible Evidence)
| Member | Requirements & Process | TDD & Testing | Implementation & DevOps | Peer Reviews |
| :--- | :--- | :--- | :--- | :--- |
| **Yusuf** | Proposal, Kanban policies, Elicitation (`IT-03`), Use Case & State UML (`IT-11`), Flow Metrics & PI #1 (`IT-12`), `CR-01`/`CR-02` Change Log, Defect Log, Week 3 & Final Reports, Evidence Index, AI Log row & `R-13` branch protection (`IT-26`) | **TDD #1** (`IT-10`), **TDD #4** (`IT-19`), `CR-01` regression tests, PR #1/`OI-02` review hardening, 10-run `NFR-02` check (`IT-26`) | Spring Boot/Maven/CI setup, `TicketFactory`, `SlaEvaluationService`, `CR-01` escalation logic | Reviewed & merged PR #3, #6, #8, #11, #14, #16 |
| **Alper** | Requirements Baseline (`IT-05`), Form Specs & Decision Table (`IT-06`), Class Diagram & SRS v1.0–v1.2 (`IT-14`, `IT-21`, `IT-24`), PI #2 & AI/Dependency Log (`IT-24`), `NFR-04` Setup Trial on Windows (`DEF-04`) | **TDD #2** (`IT-13`), **TDD #5** (`IT-14`), 4 JPA integration tests, Fault Injection (`IT-21`) | `TicketLifecycleService`, `AuditTrail`, JPA persistence adapters & `@Version` locking | Reviewed PR #1, #4, #7, #9, #12 |
| **Buğra** | Scenarios & ACs (`IT-08`), Sequence Diagrams (`IT-17`), Risk Register (`IT-09`), Setup Guide (`IT-22`), `NFR-01` benchmark & Rollback/Recovery Rehearsal (`IT-25`), `v1.0.0` release tag | **TDD #3** (`IT-16`), **TDD #6** (`IT-17`), Bonus TDD (`DEF-01`: 5 domain + 2 API tests), PostgreSQL & 3 HTTP Acceptance Tests | REST API & `ApiExceptionHandler`, `ServiceDashboardService`, `OR-02` CI gate, Dockerfile & Docker Compose + Seeder | Reviewed PR #2, #5, #10, #13, #15 |

---

## 6. Unresolved Limitations & 15-Minute Demonstration Outline
* **Unresolved Limitations:** See [`docs/client-acceptance.md`](client-acceptance.md) §3 (API-only MVP without GUI, synthetic actor fields without SSO/LDAP, local-only Compose trust auth).
* **15-Minute Team Demo Plan:**
  1. *(2 min — Yusuf)* Client problem, 5-capability MVP scope, Kanban board & Process Improvements.
  2. *(4 min — Buğra)* Live Docker Compose run (`/api/health`, 30 seeded tickets, normal create→assign→resolve flow, invalid jump `409` & reopen limit `409`).
  3. *(3 min — Yusuf)* Representative TDD cycle (`IT-10` or `IT-19` Red→Green→Refactor commits) + `CR-01` requirement-to-test trace.
  4. *(3 min — Alper)* Persistence/Fault Injection evidence, SRS v1.2 traceability, and Independent Setup Trial (`NFR-04`).
  5. *(3 min — Buğra)* GitHub Actions CI run (`46925637345` + controlled fail/fix `46692442444`) and Rollback/Recovery demonstration (`v1.0.0` → faulty `v1.1.0` → `v1.0.0` + `scripts/smoke-check.sh`, `docs/release/rollback-rehearsal.md`).
