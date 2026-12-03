# Kanban Board Setup & Week 1–2 Task Distribution

**Team:** Yusuf, Alper, Buğra  
**Method:** Kanban (3-person team)  
**Project:** University IT Help Desk & Service Request Workflow (Topic 4)

---

## 1. Jira Kanban Board Configuration (Day 1)

### Columns & WIP Limits
| Column | WIP Limit | Entry Policy | Exit Policy |
| :--- | :--- | :--- | :--- |
| **Backlog** | Unlimited | Item has title, brief description, and linked Requirement ID (if applicable) | Prioritized and refined with clear Acceptance Criteria |
| **Ready** | **4** | Clear scope, Acceptance Criteria written, dependencies identified | A team member pulls the item (respecting `In Progress` WIP limit) |
| **In Progress** | **3** (1/person) | Assigned to 1 owner; feature branch created (`feat/IT-XX-short-name`) | Code + TDD/unit tests pass locally; PR opened with Requirement ID |
| **In Review** | **2** | PR opened and CI checks are GREEN | Peer review completed with substantive comments; approved & merged |
| **Done** | Unlimited | Merged to `main`, CI green on `main`, docs/traceability updated | Meets full Definition of Done |

### Blocked Item Policy
* If a card is blocked for >12 hours, add the `BLOCKED` label/flag in Jira, comment with the exact blocker and owner, and notify the team immediately. Blocked items still count toward WIP limits until resolved.

### Definition of Done (DoD v1.1)
An item may move to `Done` **only** when:
1. All Acceptance Criteria are satisfied.
2. Relevant automated tests (TDD unit tests / integration tests) are written and passing.
3. Code has been peer-reviewed by another team member with meaningful feedback (not just "LGTM").
4. CI pipeline (`mvn verify` + JaCoCo `OR-02` gate) passes on the PR and after merge to `main`, **and the Docker-backed PostgreSQL and acceptance suites ran with 0 skips** (v1.1, Process Improvement #2, see `docs/kanban-flow-metrics.md` §5).
5. Related documentation (SRS, UML, Traceability Matrix, or Setup Guide) is updated if affected.
6. No critical defect blocks intended behavior.

---

## 2. Week 1 Cards (Project Launch & Initial Setup)

### Yusuf
* **`IT-01` Finalize & Submit Proposal**
  * Review `docs/01-proposal.md` with Alper and Buğra, confirm simulated client details, submit to instructor.
* **`IT-02` Set Up Jira Kanban Board & Flow Policies**
  * Create columns, WIP limits (`Ready: 4`, `In Progress: 3`, `In Review: 2`), `BLOCKED` flag policy, and cycle-time tracking (`In Progress` → `Done`).
* **`IT-03` Conduct Elicitation Technique #1 (Simulated Client Interview)**
  * Document structured interview questions, findings, assumptions, and requirement candidates in `docs/elicitation-notes.md`.

### Alper
* **`IT-04` Initialize Shared Git Repository & Java/Maven Skeleton**
  * Create GitHub repo, grant instructor read access, configure `main` branch protection (require PR + passing CI), initialize Java 21 + Spring Boot + Maven + JUnit 5 + JaCoCo project.
* **`IT-05` Draft Initial Requirements Baseline (6 User, 12 System, 4 NFR)**
  * Classify each requirement on both dimensions (User vs. System, Functional vs. Non-Functional) with ID, source, rationale, priority, dependencies, status, version, and verification method.
* **`IT-06` Write 2 Form-Based Specifications & 1 Decision Table**
  * Form-based specs: (1) Ticket Lifecycle Transition, (2) SLA Deadline Calculation.
  * Decision Table: Role × Current State × Action → Allowed/Rejected outcome.

### Buğra
* **`IT-07` Configure Initial CI Pipeline (Pipeline as Code)**
  * Add `.github/workflows/ci.yml` (or `Jenkinsfile`) running `mvn clean verify` + JUnit test reports + JaCoCo report on every push and PR. Verify it runs green on initial skeleton.
* **`IT-08` Write 3 Detailed Scenarios & Initial Acceptance Criteria**
  * Cover: (1) Normal ticket lifecycle, (2) Unauthorized / invalid transition exception, (3) SLA deadline & reopening limit boundary.
* **`IT-09` Create Feasibility Analysis & Initial Risk Register**
  * Document technical/time/data feasibility and maintain `docs/risk-register.md`.

---

## 3. Week 2 Cards (First Tested Increment, SRS v1 & UML Baseline)

### Yusuf
* **`IT-10` [TDD #1] Ticket Creation & Validation Rules**
  * Strict Red–Green–Refactor cycle (save Red commit + failure output, Green commit + pass output, Refactor commit) for title/description/category/priority validation and initial `OPEN` state.
* **`IT-11` Create UML Use Case Diagram & State Diagram**
  * System boundary + 4 stakeholder actors (Use Case); Ticket lifecycle states & guards (State Diagram).
* **`IT-12` Peer Review Alper's PRs (`IT-13`, `IT-14`) & Log First Flow Metrics**
  * Record Week 2 Throughput, WIP breaches (if any), and initial Cycle Time.

### Alper
* **`IT-13` [TDD #2] State Transition Machine & Role Permission Rules**
  * Strict Red–Green–Refactor cycle testing valid transitions, invalid state jumps, mandatory resolution note for `RESOLVED`, and role permissions (`REQUESTER`, `TECHNICIAN`, `MANAGER`).
* **`IT-14` Create Core Domain Class Diagram & Assemble SRS v1**
  * Assemble Chapter 4-based SRS in `docs/srs.md`, linking diagrams and requirements. Conduct Independent Requirements Review (instructor or peer team) and log findings.
* **`IT-15` Peer Review Buğra's PRs (`IT-16`, `IT-17`)**

### Buğra
* **`IT-16` [TDD #3] Ticket Reopening Limit Rule (`reopenCount < 2`)**
  * Strict Red–Green–Refactor cycle for reopening boundary (`0 → 1`, `1 → 2`, reject at `2`).
* **`IT-17` Create 2 UML Sequence Diagrams & Basic REST Endpoints**
  * Sequence #1: Normal ticket creation → assignment → resolution.
  * Sequence #2: Alternative/failure path (unauthorized transition or reopen limit exceeded).
  * Expose initial REST endpoints (`POST /api/tickets`, `GET /api/tickets/{id}`, `PATCH /api/tickets/{id}/status`).
* **`IT-18` Peer Review Yusuf's PRs (`IT-10`, `IT-11`)**

---

## 4. Cross-Review Rotation Rule
* **Yusuf** reviews **Alper**
* **Alper** reviews **Buğra**
* **Buğra** reviews **Yusuf**
*(Every PR must reference its Jira/Requirement ID, e.g., `feat/IT-10-ticket-validation`, and receive at least 1 substantive review comment before merging.)*
