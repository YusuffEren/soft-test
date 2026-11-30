# Form-Based Specifications and Decision Table (IT-06)

**Project:** University IT Help Desk & Service Request Workflow (Topic 4)  
**Authors:** Alper (Lead), Yusuf, Buğra  
**Version:** 1.0  
**Related Requirements:** SR-03, SR-04, SR-05, SR-06, SR-07, SR-08, SR-09

---

## 1. Form-Based Specification #1 — Transition Ticket Status

| Field | Specification |
| :--- | :--- |
| **Operation Name** | `TransitionTicketStatus` (`PATCH /api/tickets/{ticketId}/status`) |
| **Linked Requirements** | SR-03, SR-04, SR-05, SR-06, SR-07, SR-10 |
| **Inputs** | • `ticketId` (UUID / Long, required)<br>• `targetStatus` (Enum: `ASSIGNED`, `IN_PROGRESS`, `RESOLVED`, `REOPENED`, `CLOSED`, required)<br>• `actorId` (String, required)<br>• `actorRole` (Enum: `REQUESTER`, `TECHNICIAN`, `MANAGER`, required)<br>• `assigneeId` (String, required only when `targetStatus == ASSIGNED`)<br>• `note` (String, required with length ≥ 10 when `targetStatus == RESOLVED`; optional otherwise) |
| **Preconditions** | • A ticket with `ticketId` exists in persistence.<br>• `actorId` and `actorRole` represent an authenticated synthetic user context. |
| **Business Rules & Guards** | 1. `(currentStatus, targetStatus)` must be in the allowed transition set: `(OPEN→ASSIGNED)`, `(ASSIGNED→IN_PROGRESS)`, `(IN_PROGRESS→RESOLVED)`, `(RESOLVED→CLOSED)`, `(RESOLVED→REOPENED)`, `(REOPENED→IN_PROGRESS)`.<br>2. Role authorization must match the Decision Table in Section 3.<br>3. If `targetStatus == RESOLVED`, `note` must be non-blank and `note.trim().length() >= 10`.<br>4. If `targetStatus == REOPENED`, `ticket.reopenCount < 2`. |
| **Postconditions (Success)** | • `ticket.status` is updated to `targetStatus`.<br>• If `targetStatus == ASSIGNED`, `ticket.assigneeId = assigneeId`.<br>• If `targetStatus == RESOLVED`, `ticket.resolutionNote = note` and `ticket.resolvedAt = clock.instant()`.<br>• If `targetStatus == REOPENED`, `ticket.reopenCount` is incremented by 1.<br>• An immutable `AuditEntry` is appended with `(ticketId, oldStatus, targetStatus, actorId, actorRole, clock.instant(), note)`.<br>• Returns HTTP `200 OK` with updated ticket payload. |
| **Exceptions & Error Outcomes** | • Ticket not found → HTTP `404 Not Found` (`TICKET_NOT_FOUND`), no state change.<br>• Role not permitted or actor is not owner/assignee → HTTP `403 Forbidden` (`UNAUTHORIZED_TRANSITION`), no state change.<br>• Invalid state jump → HTTP `409 Conflict` (`INVALID_STATE_TRANSITION`), no state change.<br>• `reopenCount >= 2` on `RESOLVED → REOPENED` → HTTP `409 Conflict` (`REOPEN_LIMIT_EXCEEDED`), no state change.<br>• Missing/short resolution note on `IN_PROGRESS → RESOLVED` → HTTP `400 Bad Request` (`RESOLUTION_NOTE_REQUIRED`), no state change. |

---

## 2. Form-Based Specification #2 — Evaluate Ticket SLA Deadline

| Field | Specification |
| :--- | :--- |
| **Operation Name** | `EvaluateTicketSla` (invoked on creation & dashboard/detail reads) |
| **Linked Requirements** | SR-08, SR-09, NFR-02 |
| **Inputs** | • `ticket.priority` (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`)<br>• `ticket.createdAt` (UTC `Instant`)<br>• `ticket.status` (current `TicketStatus`)<br>• `clock` (injected `java.time.Clock` in UTC) |
| **Preconditions** | • `ticket.createdAt` is non-null UTC timestamp.<br>• `clock` is non-null. |
| **SLA Mapping Rule** | • `CRITICAL` → `createdAt + 2 hours`<br>• `HIGH` → `createdAt + 8 hours`<br>• `MEDIUM` → `createdAt + 24 hours`<br>• `LOW` → `createdAt + 72 hours` |
| **Boundary Conditions** | • If `status` is `RESOLVED` or `CLOSED` → `overdue = false` (SLA clock stopped).<br>• If `clock.instant().isBefore(slaDeadline)` → `overdue = false`.<br>• If `clock.instant().equals(slaDeadline)` → `overdue = false` (exact deadline instant is still on time).<br>• If `clock.instant().isAfter(slaDeadline)` (even by 1 millisecond) and status is active (`OPEN`, `ASSIGNED`, `IN_PROGRESS`, `REOPENED`) → `overdue = true`. |
| **Postconditions** | • Returns immutable `SlaEvaluation(slaDeadline, overdue, remainingOrOverdueMinutes)`.<br>• Does not mutate ticket persistence state on read. |
| **Exceptions & Error Outcomes** | • Null `priority` or null `createdAt` → throws `IllegalArgumentException` (prevented at creation by SR-01). |

---

## 3. Decision Table — Ticket Status Transition & Authorization

**Legend:** `Y` = Condition True, `N` = Condition False, `-` = Irrelevant (Don't Care).

| Rule # | Actor Role | Current State | Target State | Owner / Assignee Match? | Resolution Note ≥ 10 chars? | `reopenCount < 2`? | Outcome | New State / Error Code |
| :---: | :--- | :--- | :--- | :---: | :---: | :---: | :--- | :--- |
| **R1** | `MANAGER` | `OPEN` | `ASSIGNED` | - | - | - | **Allow** | `ASSIGNED` (HTTP 200) |
| **R2** | `REQUESTER` / `TECHNICIAN` | `OPEN` | `ASSIGNED` | - | - | - | **Reject** | `403 UNAUTHORIZED_TRANSITION` |
| **R3** | `TECHNICIAN` | `ASSIGNED` | `IN_PROGRESS` | `Y` (Assignee) | - | - | **Allow** | `IN_PROGRESS` (HTTP 200) |
| **R4** | `TECHNICIAN` | `ASSIGNED` | `IN_PROGRESS` | `N` (Other Tech) | - | - | **Reject** | `403 UNAUTHORIZED_TRANSITION` |
| **R5** | `TECHNICIAN` | `IN_PROGRESS` | `RESOLVED` | `Y` (Assignee) | `Y` | - | **Allow** | `RESOLVED` (HTTP 200) |
| **R6** | `TECHNICIAN` | `IN_PROGRESS` | `RESOLVED` | `Y` (Assignee) | `N` | - | **Reject** | `400 RESOLUTION_NOTE_REQUIRED` |
| **R7** | `REQUESTER` | `RESOLVED` | `REOPENED` | `Y` (Owner) | - | `Y` | **Allow** | `REOPENED`, `reopenCount++` (HTTP 200) |
| **R8** | `REQUESTER` | `RESOLVED` | `REOPENED` | `Y` (Owner) | - | `N` | **Reject** | `409 REOPEN_LIMIT_EXCEEDED` |
| **R9** | `REQUESTER` | `RESOLVED` | `REOPENED` | `N` (Other User) | - | - | **Reject** | `403 UNAUTHORIZED_TRANSITION` |
| **R10** | `MANAGER` | `RESOLVED` | `CLOSED` | - | - | - | **Allow** | `CLOSED` (HTTP 200) |
| **R11** | `REQUESTER` | `RESOLVED` | `CLOSED` | `Y` (Owner) | - | - | **Allow** | `CLOSED` (HTTP 200) |
| **R12** | `TECHNICIAN` | `REOPENED` | `IN_PROGRESS` | `Y` (Assignee) | - | - | **Allow** | `IN_PROGRESS` (HTTP 200) |
| **R13** | Any Role | Any State | Any non-adjacent State (e.g., `OPEN → CLOSED`) | - | - | - | **Reject** | `409 INVALID_STATE_TRANSITION` |

*(Note: `MANAGER` may also execute R3, R5, R7, and R12 as supervisory override when required by operational policy, still respecting note and reopen-limit guards.)*
