# soft-test — University IT Help Desk & Service Request Workflow

Software Engineering Semester Project — Process Management, Requirements Engineering, and DevOps (**Topic 4**).

## Team & Methodology
* **Team:** Yusuf, Alper, Buğra
* **Methodology:** Kanban (`Backlog` → `Ready [4]` → `In Progress [3]` → `In Review [2]` → `Done`)
* **Tech Stack:** Java 21, Spring Boot 3, Maven, JUnit 5, JaCoCo, PostgreSQL/H2, GitHub Actions, Docker

## Individual Task Guides (Turn-by-Turn)
* [Yusuf's Guide](docs/guides/01-yusuf-guide.md) — 👉 **ACTIVE TURN NOW** (Rotation 3: Review & merge PR #6 `IT-17`)
* [Alper's Guide](docs/guides/02-alper-guide.md) — ✅ Rotation 2 done (Reviewed/merged PR #4; opened PR #5 for `IT-14` Class Diagram + SRS v1 + TDD #5 Audit Trail)
* [Buğra's Guide](docs/guides/03-bugra-guide.md) — ✅ Rotation 2 done (Reviewed/merged PR #5; opened PR #6 for `IT-17` Sequence Diagrams + REST API + TDD #6 Dashboard)

## Project Documentation
* [Project Proposal](docs/01-proposal.md)
* [Risk Register & Feasibility Notes](docs/risk-register.md)
* [Kanban Board Setup & Week 1–2 Task Distribution](docs/02-kanban-board-and-week1-tasks.md)
* [Requirements Baseline v1.0 (6 User, 12 System, 4 Measurable NFRs)](docs/03-requirements-baseline.md)
* [Form-Based Specifications & Decision Table](docs/04-specifications-and-decision-table.md)
* [Detailed Scenarios & Acceptance Criteria](docs/05-scenarios-and-acceptance-criteria.md)
* [CI Fail & Fix Evidence (OR-02 coverage gate)](docs/ci-evidence.md)
* [Requirements Elicitation Notes (`IT-03`)](docs/elicitation-notes.md)
* [UML Use Case & State Diagrams (`IT-11`)](docs/uml/use-case-and-state-diagrams.md)
* [Kanban Flow Metrics (`IT-12`)](docs/kanban-flow-metrics.md)
* [Software Requirements Specification v1.0 (`IT-14`)](docs/srs.md)
* [UML Core Domain Class Diagram (`IT-14`)](docs/uml/class-diagram.md)
* TDD Evidence: [#1 Validation](docs/tdd/tdd-01-ticket-validation.md) · [#2 State Machine](docs/tdd/tdd-02-state-machine.md) · [#3 Reopen Limit](docs/tdd/tdd-03-reopen-limit.md) · [#4 SLA Deadline](docs/tdd/tdd-04-sla-deadline.md) · [#5 Audit Trail](docs/tdd/tdd-05-audit-trail.md)

## Quick Start (Build & Test)
```bash
# Run unit tests, generate the JaCoCo report and enforce the OR-02 gate (domain line coverage >= 80%)
./mvnw clean verify

# Windows PowerShell
.\mvnw.cmd clean verify
```
