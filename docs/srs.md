# Software Requirements Specification (SRS) v1.0

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Work Item:** `IT-14`  
**Editor:** Alper (Requirements Engineering lead); contributors Yusuf, Buğra  
**Status:** Draft v1.0, awaiting Independent Requirements Review (see §10)  
**Structure:** follows the requirements document structure from Sommerville, *Software Engineering*, Chapter 4 (Preface, Introduction, Glossary, User Requirements Definition, System Architecture, System Requirements Specification, System Models, System Evolution, Appendices, Index).

> This SRS assembles and links the team's existing requirement artifacts. The requirement tables themselves live in the baseline documents and are **referenced, not copied**, so there is one source of truth for each requirement.

---

## 1. Preface

### 1.1 Intended Readership
* **Simulated client (IT Support Unit Manager)** validates scope, user requirements and acceptance criteria.
* **Course instructor and peer reviewers** perform the Independent Requirements Review (§10).
* **Development team (Yusuf, Alper, Buğra)** use it to implement, test and trace requirements.

### 1.2 Version History

| Version | Date | Author | Change |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-30 | Alper, Yusuf, Buğra | Requirements Baseline v1.0 (`IT-05`), Form-Based Specs & Decision Table (`IT-06`), Scenarios & AC (`IT-08`) |
| 0.2 | 2026-12-01 | Yusuf | Elicitation notes (`IT-03`), Use Case & State diagrams (`IT-11`) |
| 1.0 | 2026-12-01 | Alper | SRS v1 assembled (`IT-14`); Core Domain Class Diagram added; conflict `CONF-03` and open issues logged; TDD #5 (audit trail, `SR-10`) implemented |

---

## 2. Introduction

### 2.1 Purpose & Need
University IT requests currently arrive through ad-hoc emails and hallway conversations. This causes lost tickets, unclear ownership, premature closures without resolution notes, endless reopen cycles, and missed response deadlines for classroom and lab outages. The system provides one rule-enforced workflow for ticket intake, assignment, controlled lifecycle transitions, reopening limits and deterministic SLA tracking. Full context: [Project Proposal](01-proposal.md) §2–§3.

### 2.2 Scope (MVP Boundary)
1. Ticket creation & classification (`UR-01`)
2. Assignment & ownership (`UR-02`)
3. Controlled status lifecycle, role permissions, resolution notes and reopen limit (`UR-03`, `UR-04`)
4. SLA deadline calculation and overdue flag (`UR-05`)
5. Basic service dashboard (`UR-06`)

**Out of scope:** email/SMS gateways, university SSO/LDAP, automated diagnosis (see the [Use Case diagram](uml/use-case-and-state-diagrams.md) boundary notes).

### 2.3 Stakeholders
IT Support Unit Manager (client, simulated), IT Support Technician, Requester (student/staff), and Course Instructor / Lab Coordinator (indirect). Details are in [Proposal §2](01-proposal.md) and the [Elicitation Notes](elicitation-notes.md).

---

## 3. Glossary

| Term | Definition |
| :--- | :--- |
| **Ticket** | A single IT service request with title, description, category, priority, requester, status, `reopenCount`, `createdAt` and `slaDeadline`. |
| **Requester** | Student or staff member who creates a ticket; the ticket *owner*. Role `REQUESTER`. |
| **Technician** | IT staff member who works on tickets assigned to them. Role `TECHNICIAN`. |
| **Manager** | IT Support Unit Manager; assigns tickets and may perform any valid transition. Role `MANAGER`. |
| **Assignee** | The technician whose ID is stored in `ticket.assigneeId`. |
| **Status / State** | One of `OPEN`, `ASSIGNED`, `IN_PROGRESS`, `RESOLVED`, `REOPENED`, `CLOSED`. |
| **Transition** | A change from one status to another, allowed only along the state machine in `SR-04`. |
| **Resolution note** | Mandatory text (≥ 10 non-blank characters after trimming) recorded when a ticket becomes `RESOLVED` (`SR-06`). |
| **Reopen limit** | A ticket may be reopened at most 2 times (`reopenCount < 2` guard, `SR-07`, `CONF-01`). |
| **SLA deadline** | `createdAt + priority duration` (CRITICAL 2 h, HIGH 8 h, MEDIUM 24 h, LOW 72 h), computed in UTC (`SR-08`). |
| **Overdue** | `now > slaDeadline` (strictly greater) while the ticket is in an active state (`SR-09`, `CONF-02`). |
| **SLA stopped** | Status `RESOLVED` or `CLOSED`; the overdue flag is not raised (`TicketStatus.isSlaStopped()`). |
| **Audit entry** | Immutable record `(ticketId, fromStatus, toStatus, actorId, actorRole, timestamp, note)` appended on each successful transition (`SR-10`). |
| **Injected Clock** | `java.time.Clock` passed into services so time-dependent rules are deterministic in tests (`NFR-02`). |
| **WIP / Cycle Time** | Kanban process terms; see the [Kanban Board plan](02-kanban-board-and-week1-tasks.md). |

---

## 4. User Requirements Definition
The six user requirements `UR-01..UR-06`, with source, rationale, priority, dependencies and verification method, are defined in **[Requirements Baseline v1.0 §2](03-requirements-baseline.md#2-user-requirements-6-minimum)**.

Supporting material:
* **Elicitation:** [Elicitation Notes (`IT-03`)](elicitation-notes.md), simulated client interview #1
* **Scenarios:** [Scenarios 1–3](05-scenarios-and-acceptance-criteria.md#1-three-detailed-scenarios) (normal lifecycle, unauthorized/invalid transition, reopen & SLA boundary)
* **Use cases:** [Use Case Diagram UC-1..UC-7](uml/use-case-and-state-diagrams.md#1-use-case-diagram-system-boundary--actors)

---

## 5. System Architecture
* **Style:** layered Spring Boot 3 application (Java 21). The layers are REST API (`api`) → domain services (`domain`) → persistence adapter (planned).
* **Domain core (implemented):** `TicketFactory`, `TicketLifecycleService`, `SlaEvaluationService`, and the `AuditTrail` port with an `InMemoryAuditTrail` adapter. See the [Core Domain Class Diagram](uml/class-diagram.md).
* **Planned components:** REST controllers (`IT-17`), a JPA/PostgreSQL adapter (H2 for tests), a dashboard service (`SR-11`), and Docker Compose packaging.
* **Operational:** `GET /api/health` (`SR-12`); GitHub Actions CI runs `mvn clean verify` with JaCoCo on every push and PR.

---

## 6. System Requirements Specification

### 6.1 Functional System Requirements
`SR-01..SR-12` are defined in **[Requirements Baseline v1.0 §3](03-requirements-baseline.md#3-system-requirements-12-minimum)**. Precise operation contracts and the authorization matrix are in:
* **[Form-Based Spec #1 — Transition Ticket Status](04-specifications-and-decision-table.md#1-form-based-specification-1--transition-ticket-status)** (`SR-03..SR-07`, `SR-10`)
* **[Form-Based Spec #2 — Evaluate Ticket SLA Deadline](04-specifications-and-decision-table.md#2-form-based-specification-2--evaluate-ticket-sla-deadline)** (`SR-08`, `SR-09`)
* **[Decision Table R1..R13](04-specifications-and-decision-table.md#3-decision-table--ticket-status-transition--authorization)** (role × state × guard → outcome)

### 6.2 Non-Functional Requirements
`NFR-01..NFR-04` (performance, determinism, authorization integrity, setup reproducibility) are in **[Baseline §4](03-requirements-baseline.md#4-measurable-non-functional-requirements-4-minimum)**. Organizational rules `OR-01` (code review) and `OR-02` (TDD, ≥ 80% coverage) are in Baseline §5.

### 6.3 Requirements Traceability Matrix (Requirement → Design → Test)

| Req. | Design element | Verification (current) | Status |
| :--- | :--- | :--- | :--- |
| `SR-01` | `TicketFactory.create` | `TicketCreationTest` (TDD #1) | ✅ Implemented (domain) |
| `SR-02` | `TicketFactory` validation → `TicketValidationException` | `TicketCreationTest` (TDD #1) | ✅ Domain; HTTP `400` mapping pending (`IT-17`) |
| `SR-03` | `TicketLifecycleService.assign` | `TicketLifecycleTest` (TDD #2) | ✅ |
| `SR-04` | `ALLOWED_TRANSITIONS` + `InvalidStateTransitionException` | `TicketLifecycleTest` (TDD #2) | ✅ Domain; HTTP `409` pending |
| `SR-05` | `ensureAuthorized` + `UnauthorizedTransitionException` | `TicketLifecycleTest` (TDD #2) | ✅ Domain; HTTP `403` pending |
| `SR-06` | `requireValidResolutionNote` | `TicketLifecycleTest` (TDD #2) | ✅ |
| `SR-07` | `MAX_REOPEN_COUNT`, `ReopenLimitExceededException` | `TicketReopenLimitTest` (TDD #3) | ✅ |
| `SR-08` | `TicketPriority.slaDuration`, `TicketFactory` | `TicketCreationTest`, `SlaEvaluationTest` (TDD #4) | ✅ (see `OI-02`) |
| `SR-09` | `SlaEvaluationService.evaluate`, `TicketStatus.isSlaStopped` | `SlaEvaluationTest` (TDD #4) | ✅ |
| `SR-10` | `AuditTrail`, `AuditEntry`, `TicketLifecycleService.recordTransition` | `TicketAuditTrailTest` (TDD #5) | 🟡 Recording done; persistence & integration test pending |
| `SR-11` | Dashboard service (planned) | TDD #6 (Buğra) | ⏳ Planned |
| `SR-12` | `HealthController` | `HelpDeskApplicationTests` (context load); smoke test planned | 🟡 Partial |
| `NFR-02` | Injected UTC `Clock` in all services | All domain tests use fixed or mutable UTC clocks | ✅ Repeated-run evidence pending |
| `NFR-03` | `ensureAuthorized`, guards before mutation | `TicketLifecycleTest`, `TicketReopenLimitTest`, `TicketAuditTrailTest` (no entry on rejection) | 🟡 Full 3 × 6 role/state suite pending |
| `NFR-01`, `NFR-04` | — | Benchmark (Week 3/5), Independent Setup Trial (Week 5) | ⏳ Planned |

TDD evidence: [TDD #1](tdd/tdd-01-ticket-validation.md) · [TDD #2](tdd/tdd-02-state-machine.md) · [TDD #3](tdd/tdd-03-reopen-limit.md) · [TDD #4](tdd/tdd-04-sla-deadline.md) · [TDD #5](tdd/tdd-05-audit-trail.md)

---

## 7. System Models
* **Context / Use Case model:** [Use Case Diagram](uml/use-case-and-state-diagrams.md#1-use-case-diagram-system-boundary--actors) (`IT-11`)
* **Behavioural model:** [Ticket Lifecycle State Diagram](uml/use-case-and-state-diagrams.md#2-state-diagram--ticket-lifecycle-ticketstatus) (`IT-11`)
* **Structural model:** [Core Domain Class Diagram](uml/class-diagram.md) (`IT-14`)
* **Interaction models:** 2 Sequence Diagrams, normal flow and failure path (`IT-17`, Buğra), *planned*

---

## 8. System Evolution
* **Week 3–4 Change Challenge #1: Priority-Based Escalation Policy.** Overdue `HIGH`/`CRITICAL` tickets in active states will carry an escalation flag/rule. It will be logged in `docs/change-log.md`, and the state diagram, class diagram and this SRS will move to v1.1.
* **Persistence:** a JPA adapter for `Ticket` and `AuditTrail` on PostgreSQL (H2 for tests) completes `SR-10`.
* **Deferred (out of MVP scope per the Proposal):** SSO/LDAP integration and email/SMS notifications.
* **Proposal, not yet agreed:** whether the SLA clock should restart or pause when a ticket is `REOPENED`. Currently the original `slaDeadline` still applies.

---

## 9. Appendices

### 9.1 Conflict & Ambiguity Log
`CONF-01` (reopen limit) and `CONF-02` (overdue boundary and timezone) are resolved in [Baseline §6](03-requirements-baseline.md#6-resolved-conflict--ambiguity-log). New in v1.0:

| ID | Statements | Conflict / Ambiguity | Proposed Resolution | Status |
| :--- | :--- | :--- | :--- | :--- |
| **CONF-03** | Proposal scenario `T-104` says a rejected 3rd reopen leaves "an audit entry of the rejected attempt". Form-Based Spec #1 lists "no state change" for every exception, and Scenario 1 says a rejected resolve "writes no resolution audit entry". | Should rejected transition attempts be audited? | Implemented per the specification: the `SR-10` audit trail records **successful transitions only** (TDD #5). If the client wants rejected attempts tracked, add a separate *security event log* requirement rather than mixing it into the state history. | ⏳ To confirm with simulated client / team |

### 9.2 Open Issues

| ID | Issue | Raised in | Owner |
| :--- | :--- | :--- | :--- |
| `OI-01` | `remainingOrOverdueMinutes` truncates toward zero, so a ticket that is 1–59 s overdue reports `0`, the same value as the exact-deadline and stopped cases. Decide the rounding rule before the dashboard (`SR-11`). | PR #4 review | Yusuf / Buğra |
| `OI-02` | `SR-08` deadlines are asserted only for `MEDIUM` and `CRITICAL`; add `HIGH` and `LOW` (a parameterised test). | PR #4 review | Yusuf |
| `OI-03` | Resolved-late tickets return `overdue = false` (SLA stopped). `UR-05`/`UR-06` may need a "breached" indicator on the dashboard. | PR #4 review | Team |
| `OI-05` | `AuditEntry` accepts a null `actorId`, and the domain services do not reject a blank `actorId` either. Form-Based Spec #1 marks `actorId` as required. Enforce this at the REST boundary (authenticated user context) or add a domain guard. | TDD #5 self-review | Alper / Buğra |
| `OI-04` | Exception → HTTP status mapping (`400`/`403`/`409`/`404`) and error codes are specified but not implemented yet. | SRS assembly | Buğra (`IT-17`) |

### 9.3 Related Documents
[Proposal](01-proposal.md) · [Kanban Board & Tasks](02-kanban-board-and-week1-tasks.md) · [Kanban Flow Metrics](kanban-flow-metrics.md) · [Elicitation Notes](elicitation-notes.md) · [Risk Register](risk-register.md)

---

## 10. Independent Requirements Review Log
*Required by the proposal (§7): one formal review with the course instructor or a peer team. Findings and resulting revisions are recorded here.*

| Field | Value |
| :--- | :--- |
| **Reviewer(s)** | *Pending — to be arranged (instructor or peer team)* |
| **Date** | *Pending* |
| **Artifacts reviewed** | This SRS v1.0, Requirements Baseline v1.0, Form-Based Specs & Decision Table, Scenarios & AC, UML diagrams |
| **Checklist** | Completeness · Consistency (e.g. `CONF-03`) · Verifiability of each `SR`/`NFR` · Traceability UR → SR → test · Ambiguous terms |
| **Findings** | *None recorded yet. Do not fill in until the review has actually taken place.* |
| **Revisions made** | *—* |

---

## 11. Index
Assignment `SR-03` · Audit trail `SR-10`, §6.3, `CONF-03` · Dashboard `SR-11`, `UR-06` · Decision Table §6.1 · Escalation policy §8 · Health endpoint `SR-12` · Overdue `SR-09`, `CONF-02` · Reopen limit `SR-07`, `CONF-01` · Resolution note `SR-06` · Roles §3 · SLA deadline `SR-08` · State machine `SR-04`, §7
