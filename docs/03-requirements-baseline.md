# Requirements Baseline v1.1 (IT-05)

**Project:** University IT Help Desk & Service Request Workflow (Topic 4)  
**Authors:** Alper (Lead), Yusuf, Buğra  
**Version:** 1.1 (updated for `CR-01` & `CR-02`)  
**Status:** Baseline — Ready for Independent Review (Week 2)

---

## 1. Classification Scheme
Each requirement is classified on two orthogonal dimensions:
1. **Level:** `User` (high-level stakeholder capability) vs. `System` (detailed verifiable software behavior).
2. **Nature:** `Functional` (what the system does) vs. `Non-Functional` (measurable quality/operational constraints).

Domain-derived requirements are explicitly tagged in the **Source** column (`Domain`). Organizational development rules (review, CI, TDD) are listed separately in Section 5 so they are not confused with user-visible product functionality.

---

## 2. User Requirements (6 Minimum)

| ID | Statement | Classification | Source | Rationale | Priority | Dependencies | Status | Ver. | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **UR-01** | As a Requester, I want to submit an IT service ticket with a category and priority so that the IT unit can log and triage my issue. | User / Functional | Simulated Client Interview #1 | Eliminates lost email/hallway requests | Must | None | Approved | 1.0 | Acceptance Test |
| **UR-02** | As an IT Manager, I want to assign open tickets to specific IT Technicians so that every request has clear ownership. | User / Functional | Simulated Client Interview #1 | Prevents unowned tickets stalling in queue | Must | UR-01 | Approved | 1.0 | Acceptance Test |
| **UR-03** | As an IT Technician, I want to move assigned tickets through a controlled lifecycle and record resolution notes so that progress and fixes are traceable. | User / Functional | Domain / IT Unit Workflow | Enforces consistent closure quality | Must | UR-02 | Approved | 1.0 | Acceptance Test |
| **UR-04** | As a Requester, I want to reopen a resolved ticket if the issue persists, within a fair limit, so that incomplete fixes are addressed without endless loops. | User / Functional | Conflict Resolution #1 | Balances requester satisfaction and ticket discipline | Must | UR-03 | Approved | 1.0 | Acceptance Test |
| **UR-05** | As an IT Manager, I want the system to calculate and flag SLA response deadlines based on priority so that overdue classroom/lab issues are visible immediately. | User / Functional | Domain / Course Coordinator Need | Protects lectures from prolonged IT outages | Must | UR-01 | Approved | 1.0 | Acceptance Test |
| **UR-06** | As an IT Manager, I want to view a basic service dashboard summarizing tickets by status, priority, and overdue state so that I can monitor unit workload. | User / Functional | Simulated Client Interview #1 | Provides operational visibility without spreadsheets | Should | UR-01, UR-05 | Approved | 1.0 | Integration / Acceptance Test |

---

## 3. System Requirements (12 Minimum)

| ID | Statement | Classification | Source | Rationale | Priority | Dependencies | Status | Ver. | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **SR-01** | The system **shall** create a ticket with a unique ID, non-blank title (3–120 chars), non-blank description (10–1000 chars), valid category (`HARDWARE`, `SOFTWARE`, `NETWORK`, `ACCESS`), valid priority (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), initial status `OPEN`, `reopenCount = 0`, and UTC creation timestamp. | System / Functional | UR-01 | Ensures complete, valid intake records | Must | None | Approved | 1.0 | Unit (TDD #1) + Integration Test |
| **SR-02** | The system **shall** reject ticket creation requests with missing/out-of-bounds title (3–120), description (10–1000), or requester ID (1–255), or invalid category/priority, returning HTTP `400 Bad Request` with a field-level error message and persisting no record. | System / Functional | UR-01 / `CR-02` | Prevents malformed data entry and DB column overflow | Must | SR-01 | Approved | 1.1 | Unit (TDD #1, `InputLengthLimitTest`) + API Test |
| **SR-03** | The system **shall** allow only users with role `MANAGER` to assign an `OPEN` ticket to a valid `TECHNICIAN`, transitioning the ticket status from `OPEN` to `ASSIGNED` and recording the assignee ID. | System / Functional | UR-02 / Domain | Enforces assignment authority | Must | SR-01 | Approved | 1.0 | Unit (TDD #2) |
| **SR-04** | The system **shall** enforce the allowed ticket state machine: `OPEN → ASSIGNED`, `ASSIGNED → IN_PROGRESS`, `IN_PROGRESS → RESOLVED`, `RESOLVED → CLOSED`, `RESOLVED → REOPENED`, and `REOPENED → IN_PROGRESS`, rejecting all other state transitions with HTTP `409 Conflict` while preserving the existing state. | System / Functional | UR-03 / Domain | Prevents invalid lifecycle jumps (e.g., `OPEN → CLOSED`) | Must | SR-01 | Approved | 1.0 | Unit (TDD #2) |
| **SR-05** | The system **shall** enforce role-based transition permissions: `TECHNICIAN` may execute `ASSIGNED → IN_PROGRESS` and `IN_PROGRESS → RESOLVED` only on tickets assigned to them; `MANAGER` may execute any valid transition including `RESOLVED → CLOSED`; `REQUESTER` may execute `RESOLVED → REOPENED` or `RESOLVED → CLOSED` only on their own tickets. Unauthorized attempts **shall** return HTTP `403 Forbidden`. | System / Functional | UR-03 / Domain | Prevents unauthorized modifications | Must | SR-04 | Approved | 1.0 | Unit (TDD #2) + Integration Test |
| **SR-06** | The system **shall** require a non-blank resolution note between 10 and 1,000 characters when transitioning a ticket from `IN_PROGRESS` to `RESOLVED` (and cap optional transition notes at 1,000 characters and actor/assignee IDs at 255 characters); otherwise the system **shall** reject the transition with HTTP `400 Bad Request` and preserve current state. | System / Functional | UR-03 / `CR-02` | Guarantees documented fixes and prevents DB column overflow | Must | SR-04 | Approved | 1.1 | Unit (TDD #2, `InputLengthLimitTest`) |
| **SR-07** | The system **shall** permit transitioning a `RESOLVED` ticket to `REOPENED` only when `reopenCount < 2`; on success, the system **shall** increment `reopenCount` by 1. When `reopenCount >= 2`, the system **shall** reject the request with error code `REOPEN_LIMIT_EXCEEDED` (HTTP `409 Conflict`). | System / Functional | UR-04 / Conflict Resolution #1 | Caps infinite reopen cycles | Must | SR-04 | Approved | 1.0 | Unit (TDD #3) |
| **SR-08** | The system **shall** compute each ticket's SLA response deadline at creation using an injectable UTC `Clock` according to priority: `CRITICAL` = +2 hours, `HIGH` = +8 hours, `MEDIUM` = +24 hours, `LOW` = +72 hours. | System / Functional | UR-05 / Domain | Deterministic SLA deadlines testable without flaky sleeps | Must | SR-01 | Approved | 1.0 | Unit (TDD #4) |
| **SR-09** | The system **shall** mark an active ticket (`OPEN`, `ASSIGNED`, `IN_PROGRESS`, `REOPENED`) as `overdue = true` whenever `now > slaDeadline` (`now == slaDeadline` remains `overdue = false`, `escalated = false`), and compute `escalated = true` for `CRITICAL` tickets once `now > slaDeadline` and for `HIGH` tickets once `now >= slaDeadline + 60m` (`MEDIUM`, `LOW`, `RESOLVED`, and `CLOSED` are never escalated). | System / Functional | UR-05 / `CR-01` | Unambiguous deadline and priority-escalation semantics | Must | SR-08 | Approved | 1.1 | Unit (TDD #4 + `CR-01`) |
| **SR-10** | The system **shall** persist ticket records and status transition audit entries (ticket ID, from-state, to-state, actor ID, actor role, timestamp, note) so state survives application restarts. | System / Functional | UR-03 / Domain | Provides auditability and persistence | Must | SR-01, SR-04 | Approved | 1.0 | Integration Test |
| **SR-11** | The system **shall** expose a service dashboard endpoint returning total ticket counts grouped by `status`, grouped by `priority`, `overdueCount`, and `escalatedCount`, with optional filtering by `status` and `priority`. | System / Functional | UR-06 / `CR-01` | Supports manager workload and escalation overview | Should | SR-01, SR-09 | Approved | 1.1 | Unit (TDD #6 + `CR-01`) + Integration Test |
| **SR-12** | The system **shall** expose an operational health endpoint (`GET /api/health`) returning HTTP `200 OK` with JSON `{"status":"UP","service":"soft-test"}` when ready, map persistence constraint violations safely to HTTP `400` without SQL details, and log error events without exposing credentials or sensitive personal data. | System / Non-Functional (Operability) | Domain / `CR-02` | Enables automated smoke checks and safe diagnostics | Must | None | Approved | 1.1 | Automated Smoke & API Tests |

---

## 4. Measurable Non-Functional Requirements (4 Minimum)

| ID | Category | Statement (Measure, Threshold, Measurement Conditions) | Classification | Source | Priority | Status | Ver. | Verification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **NFR-01** | Performance | The service dashboard summary endpoint (`GET /api/dashboard`) **shall** respond with a 95th-percentile latency of **≤ 200 ms** under a workload of **10 concurrent requests** against a dataset of **1,000 synthetic tickets** in the local Docker Compose test environment. | System / Non-Functional | UR-06 / Simulated Client | Should | Approved | 1.0 | Automated Benchmark Script (Week 3 & 5) |
| **NFR-02** | Reliability & Determinism | All SLA deadline and state-machine unit tests **shall** execute with **0% flakiness across 10 consecutive runs** regardless of host timezone by using an injected UTC `java.time.Clock`. | System / Non-Functional | SR-08, SR-09 | Must | Approved | 1.0 | Repeated CI / JUnit Runs |
| **NFR-03** | Security / Authorization Integrity | **100% of unauthorized state transition attempts** (tested across all 3 roles and 6 states in the Decision Table) **shall** be rejected with HTTP `403 Forbidden` and cause **0 state mutations** in persistence. | System / Non-Functional | SR-05 | Must | Approved | 1.0 | Automated Security/Role Test Suite |
| **NFR-04** | Usability & Setup Reproducibility | A developer other than the original deployment author **shall** be able to clone the repository, start the system with synthetic seed data using only the Setup Guide, and create + resolve 1 ticket within **≤ 15 minutes** with **0 undocumented manual steps**. | User / Non-Functional | Course Delivery Standard | Must | Approved | 1.0 | Independent Setup Trial (Alper testing Buğra's guide in Week 5) |

---

## 5. Organizational Development Requirements (Non-Product Process Rules)
*(Separated from product requirements to avoid confusing engineering process rules with user-visible functionality.)*
* **OR-01 (Code Review Policy):** Every feature or bug-fix Pull Request targeting `main` **shall** be reviewed by at least one peer with substantive feedback and pass all CI checks before merging.
* **OR-02 (TDD & Coverage Baseline):** Core domain rules (`edu.university.helpdesk.domain.*` and `service.*`) **shall** be developed using Red–Green–Refactor TDD and maintain **≥ 80% line coverage** measured by JaCoCo.

---

## 6. Resolved Conflict / Ambiguity Log

| Conflict ID | Stakeholders / Statements | Conflict / Ambiguity | Resolution & Rationale | Affected Requirements |
| :--- | :--- | :--- | :--- | :--- |
| **CONF-01** | **Requester:** "I want to reopen my ticket whenever the fix doesn't work." vs. **IT Manager:** "Tickets must stay closed once fixed so metrics don't break." | Unlimited reopenings allow endless ping-pong and distort SLA metrics; banning reopenings frustrates users when fixes fail. | Allow up to **2 reopenings** per ticket (`reopenCount < 2`) while in `RESOLVED` state; on a 3rd attempt, reject with `REOPEN_LIMIT_EXCEEDED` and require IT Manager escalation/new ticket. | UR-04, SR-07 |
| **CONF-02** | **IT Manager:** "Flag overdue tickets fast." | "Fast" and "overdue" are ambiguous (does `now == deadline` count as overdue? Which timezone?). | Standardized all timestamps to **UTC** via injectable `Clock`; defined overdue strictly as `now > slaDeadline` (inclusive boundary `now == slaDeadline` is on time); specified measurable NFR-01 (`≤ 200 ms` for 1,000 tickets). | SR-08, SR-09, NFR-01, NFR-02 |
