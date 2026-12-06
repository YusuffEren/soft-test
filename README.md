# soft-test — University IT Help Desk & Service Request Workflow

Software Engineering Semester Project — Process Management, Requirements Engineering, and DevOps (**Topic 4**).

**Release:** [`v1.0.0`](https://github.com/YusuffEren/soft-test/releases/tag/v1.0.0) (final assessment release, `main` at `3391127`)

## Team & Methodology
* **Team:** Yusuf, Alper, Buğra
* **Methodology:** Kanban (`Backlog` → `Ready [4]` → `In Progress [3]` → `In Review [2]` → `Done`)
* **Tech Stack:** Java 21, Spring Boot 3, Maven, JUnit 5, JaCoCo, PostgreSQL/H2, GitHub Actions, Docker

## Individual Task Guides (Turn-by-Turn)
* [Yusuf's Guide](docs/guides/01-yusuf-guide.md) — ✅ Final review & `IT-26` done (Merged PR #14 `IT-25`; enabled `main` branch protection `R-13`; opened PR #15 with Yusuf's AI log row & 10-run `NFR-02` verification)
* [Alper's Guide](docs/guides/02-alper-guide.md) — ✅ Rotation 4 done (PR #13 merged: PI #2, SRS v1.2, AI/Dependency Log, `NFR-04` Windows trial + `DEF-04`). Still open: Independent Review `docs/srs.md` §10, `CONF-03`
* [Buğra's Guide](docs/guides/03-bugra-guide.md) — ✅ Final release done (Merged PR #15 `IT-26`; tagged `v1.0.0` on `main`)

## Project Documentation
* [Master Evidence Index](docs/evidence-index.md)
* [Final Project Report (Draft for v1.0.0)](docs/07-final-report.md)
* [Project Proposal](docs/01-proposal.md)
* [Risk Register & Feasibility Notes](docs/risk-register.md)
* [Kanban Board Setup & Week 1–2 Task Distribution](docs/02-kanban-board-and-week1-tasks.md)
* [Requirements Baseline v1.0 (6 User, 12 System, 4 Measurable NFRs)](docs/03-requirements-baseline.md)
* [Form-Based Specifications & Decision Table](docs/04-specifications-and-decision-table.md)
* [Detailed Scenarios & Acceptance Criteria](docs/05-scenarios-and-acceptance-criteria.md)
* [Week 3 Integrated Progress Report](docs/06-week3-progress-report.md)
* [Requirements Change Log (`CR-01` & `CR-02`)](docs/change-log.md)
* [Defect Log & Root-Cause Learning (4 Real Defects)](docs/defect-log.md)
* [Simulated Client Acceptance & Limitations](docs/client-acceptance.md)
* [CI Fail & Fix Evidence (OR-02 coverage gate)](docs/ci-evidence.md)
* [`NFR-01` Dashboard Benchmark](docs/testing/nfr-01-benchmark.md)
* [`NFR-02` Determinism Check (10 Consecutive Runs)](docs/testing/nfr-02-determinism.md)
* [Rollback & Recovery Rehearsal (`v1.0.0` → faulty `v1.1.0` → `v1.0.0`)](docs/release/rollback-rehearsal.md)
* [Requirements Elicitation Notes (`IT-03`)](docs/elicitation-notes.md)
* [UML Use Case & State Diagrams (`IT-11`)](docs/uml/use-case-and-state-diagrams.md)
* [Kanban Flow Metrics & Process Improvements #1–#2 (`IT-12`, `IT-24`)](docs/kanban-flow-metrics.md)
* [Software Requirements Specification v1.2 (`IT-14`, `IT-21`, `IT-24`)](docs/srs.md)
* [Fault Injection Experiment (`IT-21`)](docs/testing/fault-injection.md)
* [Responsible AI Usage & Dependency/License Log (`IT-24`)](docs/ai-and-dependencies-log.md)
* [Setup Guide: Docker Compose test deployment (`IT-22`)](docs/setup-guide.md)
* [UML Core Domain Class Diagram (`IT-14`)](docs/uml/class-diagram.md)
* [UML Sequence Diagrams (`IT-17`)](docs/uml/sequence-diagrams.md)
* TDD Evidence: [#1 Validation](docs/tdd/tdd-01-ticket-validation.md) · [#2 State Machine](docs/tdd/tdd-02-state-machine.md) · [#3 Reopen Limit](docs/tdd/tdd-03-reopen-limit.md) · [#4 SLA Deadline](docs/tdd/tdd-04-sla-deadline.md) · [#5 Audit Trail](docs/tdd/tdd-05-audit-trail.md) · [#6 Service Dashboard](docs/tdd/tdd-06-dashboard.md)

## Quick Start (Run with Docker)
```bash
docker compose up --build -d                 # app + PostgreSQL 16 + 30 synthetic tickets
curl -s http://localhost:8080/api/health     # {"service":"soft-test","status":"UP"}
```
Full steps, Windows PowerShell commands and troubleshooting: [docs/setup-guide.md](docs/setup-guide.md).

## Quick Start (Build & Test)
```bash
# Run unit tests, generate the JaCoCo report and enforce the OR-02 gate (domain line coverage >= 80%)
./mvnw clean verify

# Windows PowerShell
.\mvnw.cmd clean verify
```
