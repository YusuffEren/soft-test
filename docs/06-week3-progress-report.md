# Week 3 Integrated Progress Report (`soft-test`)

**Course:** Software Engineering Semester Project — Process Management, Requirements Engineering, and DevOps  
**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Team:** Yusuf, Alper, Buğra | **Methodology:** Kanban (3-person team)  
**Report Date:** 2026-12-02 (Project Week 3 Checkpoint)

---

## 1. Executive Summary & Current Product Increment
By the Week 3 checkpoint, the team has delivered a working, fully tested Java 21 / Spring Boot 3 MVP covering all 5 planned core capabilities:
1. Ticket creation & validation (`SR-01`, `SR-02`) — `POST /api/tickets`
2. Manager-only assignment & ownership (`SR-03`) — `PATCH /api/tickets/{id}/status`
3. Controlled ticket lifecycle, role permissions, mandatory resolution notes, and reopening limit (`SR-04..SR-07`)
4. Deterministic UTC SLA evaluation and **CR-01 Priority-Based Escalation Policy** (`SR-08`, `SR-09` v1.1)
5. Audit trail recording (`SR-10`) and filterable Service Dashboard (`SR-11` v1.1) — `GET /api/dashboard` + `GET /api/health` (`SR-12`)

---

## 2. Requirements, Modeling & Feasibility Status
* **Requirements Baseline:** `docs/03-requirements-baseline.md` (6 User, 12 System, 4 Measurable NFRs, 2 Organizational Requirements, 2 Conflict Resolutions), `docs/04-specifications-and-decision-table.md` (2 Form-Based Specs + 13-rule Decision Table), `docs/05-scenarios-and-acceptance-criteria.md` (3 Detailed Scenarios + Given–When–Then ACs), and `docs/elicitation-notes.md` (2 complementary elicitation techniques).
* **SRS & UML Models:** Chapter 4 SRS assembled in `docs/srs.md` with full traceability matrix and all 5 required UML diagrams (`docs/uml/use-case-and-state-diagrams.md`, `docs/uml/class-diagram.md`, `docs/uml/sequence-diagrams.md`).
* **Change Management:** **CR-01 (Priority-Based Escalation Policy)** logged in `docs/change-log.md` and implemented with revised tests and full regression verification.
* **Feasibility & Risk Management:** Living risk register (`docs/risk-register.md`, PR #7) tracks 14 risks (`R-01..R-14`). Key open items for Weeks 4–5: replacing in-memory repository with PostgreSQL persistence (`R-06`), completing the Independent Requirements Review (`R-10`), and confirming `main` branch protection (`R-13`).

---

## 3. TDD, Testing & CI Evidence Summary
* **6/6 Attributable TDD Cycles Completed** (exceeding minimum `max(5, 3) = 5`, 2 cycles per member):
  * **TDD #1 (`IT-10`, Yusuf):** Ticket creation & validation (`docs/tdd/tdd-01-ticket-validation.md`)
  * **TDD #2 (`IT-13`, Alper):** State transition machine & role permissions (`docs/tdd/tdd-02-state-machine.md`)
  * **TDD #3 (`IT-16`, Buğra):** Ticket reopening limit (`docs/tdd/tdd-03-reopen-limit.md`)
  * **TDD #4 (`IT-19`, Yusuf):** Deterministic UTC SLA evaluation (`docs/tdd/tdd-04-sla-deadline.md`)
  * **TDD #5 (`IT-14`, Alper):** Immutable transition audit trail (`docs/tdd/tdd-05-audit-trail.md`)
  * **TDD #6 (`IT-17`, Buğra):** Service dashboard summary & filtering (`docs/tdd/tdd-06-dashboard.md`)
* **Automated Verification & Coverage:** **66/66 JUnit 5 & MockMvc tests pass**; JaCoCo line coverage in `edu.university.helpdesk.domain` exceeds **97%** (enforced automatically by the `OR-02` ≥ 80% JaCoCo CI gate).
* **CI Fail & Fix Evidence:** Documented controlled failure (`77c93f8`, GitHub Actions Run `46692442444`) and fix (`16d11f6`, Run `46692505424`) in `docs/ci-evidence.md`.

---

## 4. Initial NFR Checks & Kanban Process Improvement #1
* **NFR-02 (Determinism):** Partially verified — no test failed intermittently in any CI run thanks to the injected UTC `java.time.Clock` (explicit 10-consecutive-run record scheduled before final delivery).
* **NFR-03 (Authorization Integrity):** Partially verified — core unauthorized role/ownership transitions return HTTP `403 Forbidden` with 0 state mutations (`TicketLifecycleTest` + `TicketApiTest`); full 3 roles × 6 states matrix test pending (`docs/srs.md` §6.3).
* **NFR-01 (Dashboard Performance ≤ 200 ms for 1,000 tickets) & NFR-04 (Independent Setup ≤ 15 min):** Scheduled for Week 4–5 once Docker Compose + PostgreSQL deployment is live.
* **Process Improvement #1:** Documented with before/after metrics in `docs/kanban-flow-metrics.md` (pre-merge review compliance rose from **66.7% (2 of 3 PRs)** in Rotation 1 to **100%** in Rotation 2+, and max `In Review` wait dropped from **~17.8 h** on PR #2 to **< 30 min** on PRs #3–#5).

---

## 5. Remaining Scope Forecast (Weeks 4–6)
| Week | Owner | Planned Deliverables |
| :---: | :--- | :--- |
| **Week 4** | **Alper** | Review PR #7 & PR #9; add **3 Persistence Integration Tests** (H2/PostgreSQL), **Fault Injection Experiment** (`docs/testing/fault-injection.md`), and conduct **Independent Requirements Review** (`docs/srs.md` §10). |
| **Week 4–5** | **Buğra** | Add **Dockerfile + Docker Compose** (App + PostgreSQL + synthetic seed data), `docs/setup-guide.md`, **3 Acceptance Tests**, NFR-01 benchmark, and **Rollback / Recovery Rehearsal**. |
| **Week 5–6** | **Yusuf** | Log **Change #2**, analyze **3 Significant Defects** (`docs/defect-log.md`), capture usability/client acceptance feedback, assemble `docs/evidence-index.md` & Final Report, and coordinate release `v1.0.0` + Demo. |
