# soft-test — University IT Help Desk & Service Request Workflow

Software Engineering Semester Project — Process Management, Requirements Engineering, and DevOps (**Topic 4**).

## Team & Methodology
* **Team:** Yusuf, Alper, Buğra
* **Methodology:** Kanban (`Backlog` → `Ready [4]` → `In Progress [3]` → `In Review [2]` → `Done`)
* **Tech Stack:** Java 21, Spring Boot 3, Maven, JUnit 5, JaCoCo, PostgreSQL/H2, GitHub Actions, Docker

## Individual Task Guides (Turn-by-Turn)
* [Yusuf's Guide](docs/guides/01-yusuf-guide.md) — ✅ Initial turn done (`IT-10` PR ready for review)
* [Alper's Guide](docs/guides/02-alper-guide.md) — 👉 **ACTIVE TURN NOW** (Review `IT-10` PR → Start `IT-13` TDD #2)
* [Buğra's Guide](docs/guides/03-bugra-guide.md) — ⏳ Next turn (Review `IT-13` PR → Start `IT-16` TDD #3)

## Project Documentation
* [Project Proposal](docs/01-proposal.md)
* [Kanban Board Setup & Week 1–2 Task Distribution](docs/02-kanban-board-and-week1-tasks.md)
* [Requirements Baseline v1.0 (6 User, 12 System, 4 Measurable NFRs)](docs/03-requirements-baseline.md)
* [Form-Based Specifications & Decision Table](docs/04-specifications-and-decision-table.md)
* [Detailed Scenarios & Acceptance Criteria](docs/05-scenarios-and-acceptance-criteria.md)

## Quick Start (Build & Test)
```bash
# Run unit tests and generate JaCoCo coverage report
./mvnw clean verify

# Windows PowerShell
.\mvnw.cmd clean verify
```
