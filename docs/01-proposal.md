# Project Proposal: University IT Help Desk and Service Request Workflow

**Course:** Software Engineering Semester Project — Process Management, Requirements Engineering, and DevOps  
**Topic:** Topic 4 — IT Help Desk and Service Request Workflow  
**Project Duration:** 6 Weeks (Continuous Kanban Flow aligned with Weeks 1–2, Weeks 3–4, and Weeks 5–6 checkpoints)

---

## 1. Team Members and Method Selection

### Team Roster
All three members participate in requirements engineering, Test-Driven Development (TDD), Java implementation, and peer code reviews. Coordination focus areas are assigned for accountability, not as exclusive silos:

| Member | Coordination Focus | Shared Technical Responsibilities |
| :--- | :--- | :--- |
| **Yusuf** | Kanban Flow Coordinator, Domain Core, Change & Defect Tracking | Requirements, ≥2 TDD cycles, Java implementation, Peer Reviews |
| **Alper** | Requirements Engineering, Business Rules, Integration & Coverage QA | Requirements, ≥2 TDD cycles, Java implementation, Peer Reviews |
| **Buğra** | CI/CD Pipeline, Persistence, Docker Packaging & Acceptance Testing | Requirements, ≥2 TDD cycles, Java implementation, Peer Reviews |

### Selected Methodology: Kanban
* **Justification:** Under course rules, Kanban is designated for 3–5 student teams, matching our 3-person roster without introducing artificial Sprint structures or velocity metrics. Furthermore, an IT Help Desk workflow is inherently flow-based, making Kanban practices (Work-in-Progress limits, explicit column entry/exit policies, cycle time, throughput, work item age, and bottleneck analysis) directly relevant to both our development process and the problem domain.
* **Workflow Columns & WIP Limits:** `Backlog` → `Ready (WIP: 4)` → `In Progress (WIP: 3)` → `In Review (WIP: 2)` → `Done`.
* **Cycle Time Definition:** Measured from the moment a work item enters `In Progress` until it meets the Definition of Done and moves to `Done`.
* **Engineering Practices:** We combine Kanban with XP engineering practices—specifically strict Red–Green–Refactor TDD for core business rules, continuous integration, and mandatory peer code reviews via short-lived feature branches and Pull Requests.

---

## 2. Client Profile and Stakeholders

### Client Profile (Simulated Client)
* **Role:** University IT Support Unit Manager (Simulated Client — explicitly documented as simulated; no real organizational meetings will be fabricated).
* **Operating Context:** A university IT unit supporting students, faculty, and administrative staff across campus labs, classrooms, and offices. Requests currently arrive via ad-hoc emails and hallway conversations, causing lost tickets, unclear ownership, repeated reopenings, and missed response deadlines.
* **Goals:** Establish a single structured workflow for ticket intake, classification, technician assignment, controlled lifecycle transitions, and basic SLA visibility.

### Stakeholders (4 Roles)
| Stakeholder Role | Relationship to System | Goals | Potential Conflicts / Constraints | Decision Authority |
| :--- | :--- | :--- | :--- | :--- |
| **IT Support Unit Manager (Client)** | Sponsor & Supervisor | Enforce SLA deadlines, track open/overdue tickets, prevent unauthorized status jumps | Wants strict auditability without slowing technicians down | Approves scope, priorities, and requirement changes |
| **IT Support Technician** | Primary Operator | Quickly claim/update assigned tickets, record resolutions clearly | Dislikes excessive mandatory fields; needs fast workflow | Executes ticket transitions within role permissions |
| **Requester (Student / Staff)** | End User | Submit issues easily, track status, reopen if unresolved | Wants immediate resolution and unlimited reopenings | Can create tickets and request reopening (within limit) |
| **Course Instructor / Lab Coordinator** | Indirectly Affected Stakeholder (Non-Operator) | Relies on timely classroom/lab IT fixes so lectures are not disrupted | Affected by SLA breaches even when another staff member logs the ticket | Escalates unresolved critical classroom issues via IT Manager |

---

## 3. Problem Statement, Expected Value, and Scope

### Problem Statement
Without a rule-enforced ticketing system, IT service requests lack consistent categorization, clear state transitions, and enforceable response deadlines. Tickets are prematurely closed without resolution notes, reopened indefinitely, or left unassigned past SLA limits.

### Expected Value
Deliver a small, reliable, test-driven service request management application that enforces workflow rules, role-based transition permissions, reopening limits, and deterministic SLA deadline tracking.

### System Boundary and Core Capabilities (5 Core Capabilities — MVP)
1. **Ticket Creation & Classification:** Requesters create service tickets with title, description, category (`HARDWARE`, `SOFTWARE`, `NETWORK`, `ACCESS`), and priority (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
2. **Assignment & Ownership:** Authorized staff assign open tickets to available IT technicians.
3. **Controlled Status Lifecycle & Permissions:** Enforce valid state transitions (`OPEN` → `ASSIGNED` → `IN_PROGRESS` → `RESOLVED` → `CLOSED`, and `RESOLVED` → `REOPENED` → `IN_PROGRESS`) with role checks, mandatory resolution notes, and a maximum reopening limit (e.g., max 2 reopenings per ticket).
4. **SLA Response Deadline Tracking:** Calculate and evaluate response/resolution deadlines per priority using an injectable `Clock` for deterministic testing.
5. **Basic Service Dashboard:** Provide summary counts by status, priority, and overdue tickets for the IT Manager.

### Explicitly Out of Scope / Deferred Features
* **Deferred 1:** Automatic machine/AI fault diagnosis or auto-remediation.
* **Deferred 2:** External email, SMS, or Slack notification gateways (simulated/logged internally only).
* **Deferred 3:** University SSO/LDAP integration and file attachment storage (role-based synthetic accounts and synthetic seed data will be used instead).

### Planned Change Challenge (Mid-Project)
* **Priority-Based Escalation Policy:** Introduce an escalation rule where overdue `HIGH`/`CRITICAL` tickets automatically flag as escalated and require IT Manager acknowledgment or reassignment—modifying existing deadline and transition logic with full regression test evidence.

---

## 4. Feasibility and Initial Risk Register

### Feasibility Summary
* **Technical & Team Capability:** All three members will work in Java 21 with Maven and JUnit 5, using Spring Boot for a clean REST API and minimal web view.
* **Data & Infrastructure:** Synthetic seed data and Docker Compose (App + PostgreSQL) keep the setup reproducible locally with zero cloud cost.
* **Time (6 Weeks):** Narrowing to 5 core capabilities without external integrations ensures full coverage of TDD, CI/CD, and requirements evidence within 6 weeks.

### Initial Risk Register
| ID | Risk | Owner | Likelihood | Impact | Mitigation |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **R-01** | Time-dependent SLA tests become flaky across timezones/runs | Yusuf | Medium | High | Inject `java.time.Clock` into all SLA services; never call `Instant.now()` directly in domain logic. |
| **R-02** | Scope creep (adding complex UI or auth) delays TDD/CI evidence | Alper | Medium | High | Enforce strict MVP boundary; defer non-core features to Backlog and review WIP limits weekly. |
| **R-03** | CI or Docker setup delayed until late weeks | Buğra | Low | High | Configure CI pipeline (`mvn test` + JaCoCo) in Week 1 and Docker Compose by Week 4. |
| **R-04** | Bottleneck in `In Review` column due to student schedules | Yusuf | Medium | Medium | Enforce WIP limit of 2 in `In Review` and cross-review rotation within 24 hours. |

---

## 5. Planned Technology Stack and Toolchain

| Capability | Selected Tool | Purpose / Required Outcome |
| :--- | :--- | :--- |
| **Language & Framework** | Java 21 + Spring Boot 3 | Core domain rules, REST API, and lightweight dashboard |
| **Build & Unit/TDD Tests** | Maven + JUnit 5 + Mockito + JaCoCo | Repeatable build, TDD evidence, ≥80% core line coverage |
| **Database** | PostgreSQL (Docker) / H2 (Tests) | Persistence, integration tests, synthetic seed data |
| **Version Control** | Git + GitHub | Short-lived feature branches, PRs, peer reviews, release tags |
| **Continuous Integration** | GitHub Actions (or Jenkins) | Pipeline as code: build, tests, coverage, Docker packaging |
| **Packaging & Deployment** | Docker + Docker Compose | Reproducible test deployment, health check, rollback rehearsal |
| **Work Management** | Jira (Kanban Board) | Backlog, WIP limits, cycle time, throughput, work item age |
| **Documentation** | Repository `docs/` (Markdown + Mermaid) | Versioned SRS, UML diagrams, ADRs, Change Log, Evidence Index |

---

## 6. Preliminary Requirements Artifacts

### Three Candidate Requirements
* **CR-01 (User / Functional):** As an IT Technician, I want to transition an assigned ticket through defined lifecycle states so that requesters and managers can track accurate progress.
* **CR-02 (System / Functional):** The system **shall** reject any ticket status transition that violates the allowed state machine or is attempted by a user without the required role permission, preserving the current ticket state and returning an explicit error reason.
* **CR-03 (System / Non-Functional — Reliability/Testability):** The system **shall** evaluate ticket SLA deadline compliance deterministically against UTC timestamps within 50 ms per evaluation for a dataset of 1,000 synthetic tickets in the local Docker test environment.

### One Preliminary Scenario: Ticket Resolution and Reopening Limit
* **Initial Conditions:** Ticket `T-104` (Priority: `HIGH`, Category: `NETWORK`) is in `IN_PROGRESS` state, assigned to Technician `tech1`, with `reopenCount = 2` (maximum allowed reopenings reached).
* **Normal Flow:** Technician `tech1` submits a resolution with non-empty resolution note `"Replaced faulty switch port"`. The system transitions `T-104` to `RESOLVED`, records the resolution timestamp, and preserves the note.
* **Exception Flow:** Requester `user1` attempts to reopen `T-104` a third time. Because `reopenCount == 2`, the system rejects the transition with `REOPEN_LIMIT_EXCEEDED`, keeps `T-104` in `RESOLVED`, and advises escalation to the IT Manager.
* **Final State:** `T-104` remains `RESOLVED` with `reopenCount = 2` and an audit entry of the rejected attempt.

### One Example of a Testable Business Rule
* **Rule (BR-03 — Controlled Reopening Limit):** A ticket in `RESOLVED` state may transition to `REOPENED` only if `reopenCount < 2` and the requester is the ticket owner or an IT Manager.
* **Acceptance Criterion (Given–When–Then):**  
  * **Given** a `RESOLVED` ticket `T-104` with `reopenCount = 2`,  
  * **When** the ticket owner requests a transition to `REOPENED`,  
  * **Then** the system rejects the request with a `ReopenLimitExceededException`, leaves the status as `RESOLVED`, and does not increment `reopenCount`.

---

## 7. Feedback, Independent Review, and Responsible AI Use

* **Feedback Cadence:** Weekly simulated client review checkpoints logged with dates, participants, findings, and backlog decisions. Unresolved questions will be logged explicitly with assumptions rather than fabricated.
* **Independent Review:** At least one formal requirements review will be conducted with the course instructor or a peer team in Week 2, with findings and revisions recorded in the SRS change history.
* **Responsible Use of AI:** Any generative AI assistance used for drafting templates, brainstorming edge cases, or boilerplate setup will be logged with purpose, adopted outputs, and manual verifications/corrections. All commits, TDD failure/pass outputs, code reviews, and CI runs will be genuinely executed and individually defensible by Yusuf, Alper, and Buğra.
