# Requirements Change Log (`docs/change-log.md`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Maintainer:** Yusuf (with Alper & Buğra)  
**Baseline:** `docs/03-requirements-baseline.md` v1.0, `docs/srs.md` v1.0  
*(ID Note — `OI-07`: `CR-01` and `CR-02` in this file denote **Change Requests**, distinct from the preliminary **Candidate Requirements** `CR-01..CR-03` in the frozen Week 1 Proposal `docs/01-proposal.md` §6.)*

---

## Change History Summary

| Request ID | Date | Requester | Summary | Affected Requirements | Impact | Decision | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **CR-01** | 2026-12-02 | Simulated Client (IT Unit Manager) / Course Topic 4 Change Challenge | Introduce **Priority-Based Escalation Policy** for overdue `CRITICAL` and `HIGH` tickets | `SR-09` (v1.0 → v1.1), `SR-11` (v1.0 → v1.1), `UR-05`, `UR-06` | Domain (`TicketPriority`, `SlaEvaluation`, `SlaEvaluationService`, `DashboardSummary`, `ServiceDashboardService`), API (`TicketResponse`), Tests (`SlaEvaluationTest`, `ServiceDashboardTest`, `DashboardApiTest`) | **Approved** | **Implemented & Verified** (PR #9, `c26e95c`) |
| **CR-02** | 2026-12-02 | Development Team (from PR #10 Persistence Review Finding) | Enforce **Domain Input Length Bounds** (`note <= 1000`, `userId <= 255`) and map persistence constraint errors to `400 VALIDATION_ERROR` without leaking SQL details | `SR-02` (v1.0 → v1.1), `SR-06` (v1.0 → v1.1), `SR-12` (v1.0 → v1.1) | Domain (`InputLimits`, `TicketFactory`, `TicketLifecycleService`), API (`ApiExceptionHandler`), Tests (`InputLengthLimitTest`, `TicketApiTest`) | **Approved** | **Implemented & Verified** (PR #11, `4fc9108`) |

---

## Detailed Change Record — `CR-01`: Priority-Based Escalation Policy

### 1. Original Criterion (`SR-09` v1.0 & `SR-11` v1.0)
* **`SR-09` v1.0:** All active tickets with `now > slaDeadline` were flagged identically as `overdue = true` without distinguishing escalation urgency by priority.
* **`SR-11` v1.0:** `DashboardSummary` returned `totalTickets`, `countByStatus`, `countByPriority`, and `overdueCount` only.

### 2. Approved Change (`SR-09` v1.1 & `SR-11` v1.1)
* **Reason:** Classroom/lab `CRITICAL` outages and prolonged `HIGH` outages require immediate visibility for the IT Manager, whereas overdue `LOW`/`MEDIUM` tickets should not flood escalation alerts.
* **New Rule (`SR-09` v1.1):**
  * `CRITICAL` active tickets escalate immediately once strictly overdue (`now > slaDeadline`).
  * `HIGH` active tickets escalate once overdue by at least **60 minutes** (`now >= slaDeadline + 60m`).
  * `MEDIUM` and `LOW` tickets never auto-escalate (`escalated = false`), even when overdue.
  * `RESOLVED` and `CLOSED` tickets stop the SLA clock (`overdue = false`, `escalated = false`).
* **New Dashboard & API Field (`SR-11` v1.1):**
  * `SlaEvaluation` exposes `boolean escalated`.
  * `TicketResponse` (`GET /api/tickets/{id}`, `POST /api/tickets`, `PATCH /api/tickets/{id}/status`) exposes `escalated`.
  * `DashboardSummary` (`GET /api/dashboard`) exposes `long escalatedCount`.

### 3. Requirement Change Through Tests (Section 7 Evidence)
* **Obsolete Expectations Replaced / Extended:**
  * The v1.0 3-argument `SlaEvaluation(slaDeadline, overdue, remainingOrOverdueMinutes)` and 4-argument `DashboardSummary(..., overdueCount)` contracts were superseded by the v1.1 records including `escalated` and `escalatedCount`.
  * Existing `DashboardApiTest.dashboardSummarizesStoredTickets` and `ServiceDashboardTest.combinedStatusAndPriorityFilters` were updated to assert `escalatedCount` alongside `overdueCount`.
* **New Behavioral & Boundary Tests Added:**
  * `SlaEvaluationTest.criticalTicketEscalatesImmediatelyWhenStrictlyOverdue` (`CRITICAL` +1 ms past deadline → `overdue = true`, `escalated = true`).
  * `SlaEvaluationTest.highPriorityTicketDoesNotEscalateBefore60MinutesOverdueAndEscalatesAt60Minutes` (`HIGH` +59m59s → `escalated = false`; `HIGH` +60m00s → `escalated = true`).
  * `SlaEvaluationTest.mediumAndLowPriorityTicketsNeverAutoEscalateEvenWhenOverdue` (`MEDIUM`/`LOW` 9 days overdue → `overdue = true`, `escalated = false`).
  * `SlaEvaluationTest.resolvedAndClosedCriticalTicketsAreNeverEscalated` (stopped SLA states never escalate).
  * `ServiceDashboardTest.escalatedCountFollowsCr01PriorityEscalationPolicy` (mixed 4 overdue tickets → `overdueCount = 4`, `escalatedCount = 2`).
* **Regression Results:** All existing 61 tests plus 5 new escalation tests (**66/66 tests**) pass under `./mvnw clean verify`, and the `OR-02` JaCoCo ≥ 80% domain coverage gate passes. *(Note: `CR-01` landed as a single requirement-change commit `0b499fb` combining the revised tests and implementation rather than a separate Red→Green split.)*
* **Reopened Ticket Escalation Decision (`OI-06`):** Reopened tickets intentionally retain their original `slaDeadline` so SLA measures end-to-end resolution from initial report. Consequently, if a `CRITICAL` ticket (or a `HIGH` ticket ≥ 60 min past deadline) is reopened after its deadline, it immediately evaluates as `escalated = true`, alerting the IT Manager to a failed fix on an already-late request.

---

## Detailed Change Record — `CR-02`: Domain Input Length Bounds & Safe Persistence Error Mapping

### 1. Original Criterion (`SR-02`, `SR-06`, `SR-12` v1.0)
* **`SR-02` / `SR-06` v1.0:** Enforced minimum resolution note length (≥ 10 non-blank characters) and non-blank user IDs, but defined no upper length bounds matching relational database columns.
* **`SR-12` v1.0:** Required safe error logging without exposing sensitive details, but `ApiExceptionHandler` did not explicitly map database constraint violations (`DataIntegrityViolationException`) away from HTTP `500`.

### 2. Approved Change (`SR-02`, `SR-06`, `SR-12` v1.1)
* **Reason:** Discovered during PR #10 (`IT-21` JPA persistence review — see `DEF-01` in `docs/defect-log.md`): inputs exceeding PostgreSQL/H2 `VARCHAR` limits (1,000 for notes, 255 for user IDs) caused HTTP `500` at commit instead of clean `400 Bad Request` domain rejections.
* **New Rule:**
  * Domain layer (`InputLimits`) enforces `note.trim().length() <= 1000` and `userId.trim().length() <= 255` before any state mutation or persistence call.
  * `ApiExceptionHandler` maps any residual `DataIntegrityViolationException` to HTTP `400 VALIDATION_ERROR` with a generic safe message and zero SQL details.

### 3. Verification & Regression Results
* **TDD Trail (PR #11):** `ee89cdd` (RED: added 5 domain tests in `InputLengthLimitTest` + 2 API tests in `TicketApiTest`; 6 of the 7 new tests failed in RED while the valid 1000-char boundary passed) → `250a5bc` (GREEN: `InputLimits` + `ApiExceptionHandler` fix).
* **Regression Results:** All **89/89 tests** (unit, JPA/H2 integration, PostgreSQL 16 integration, and 3 HTTP acceptance tests) pass in GitHub Actions CI run `46925637345` with **98.8% domain line coverage**.
