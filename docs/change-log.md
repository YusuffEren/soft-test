# Requirements Change Log (`docs/change-log.md`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Maintainer:** Yusuf (with Alper & Buğra)  
**Baseline:** `docs/03-requirements-baseline.md` v1.0, `docs/srs.md` v1.0

---

## Change History Summary

| Request ID | Date | Requester | Summary | Affected Requirements | Impact | Decision | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **CR-01** | 2026-12-02 | Simulated Client (IT Unit Manager) / Course Topic 4 Change Challenge | Introduce **Priority-Based Escalation Policy** for overdue `CRITICAL` and `HIGH` tickets | `SR-09` (v1.0 → v1.1), `SR-11` (v1.0 → v1.1), `UR-05`, `UR-06` | Domain (`TicketPriority`, `SlaEvaluation`, `SlaEvaluationService`, `DashboardSummary`, `ServiceDashboardService`), API (`TicketResponse`), Tests (`SlaEvaluationTest`, `ServiceDashboardTest`, `DashboardApiTest`) | **Approved** | **Implemented & Verified** (`feat/IT-20-escalation-change-challenge`) |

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
* **Regression Results:** All existing 61 tests plus 5 new escalation tests (**66/66 tests**) pass under `./mvnw clean verify`, and the `OR-02` JaCoCo ≥ 80% domain coverage gate passes.
