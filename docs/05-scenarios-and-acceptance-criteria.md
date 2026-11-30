# Detailed Scenarios and Acceptance Criteria (IT-08)

**Project:** University IT Help Desk & Service Request Workflow (Topic 4)  
**Authors:** Buğra (Lead), Yusuf, Alper  
**Version:** 1.0  
**Related Requirements:** UR-01..UR-06, SR-01..SR-12

---

## 1. Three Detailed Scenarios

### Scenario 1: Normal End-to-End Ticket Lifecycle (with Missing Resolution Note Exception)
* **Linked Requirements:** UR-01, UR-02, UR-03, SR-01, SR-03, SR-04, SR-06, SR-10
* **Initial Conditions:**
  * Synthetic users exist: Requester `student1` (`REQUESTER`), Manager `mgr1` (`MANAGER`), Technician `tech1` (`TECHNICIAN`).
  * UTC Clock is fixed at `2026-12-01T09:00:00Z`.
  * No open ticket exists for Room B-204 projector.
* **Normal Flow:**
  1. `student1` submits a ticket: Title `"Projector HDMI port dead in B-204"`, Category `HARDWARE`, Priority `HIGH`.
  2. System validates input, creates ticket `T-1` in status `OPEN`, sets `slaDeadline = 2026-12-01T17:00:00Z` (+8h), `reopenCount = 0`.
  3. `mgr1` assigns `T-1` to `tech1`; status becomes `ASSIGNED`.
  4. `tech1` starts work; status becomes `IN_PROGRESS`.
  5. `tech1` resolves `T-1` with note `"Replaced damaged HDMI cable and verified signal"`; status becomes `RESOLVED`.
  6. `student1` confirms fix and closes `T-1`; status becomes `CLOSED`.
* **Exception Flow (at Step 5):**
  * If `tech1` submits `RESOLVED` with an empty or 4-character note (`"done"`), the system rejects the request with HTTP `400` (`RESOLUTION_NOTE_REQUIRED`), keeps `T-1` in `IN_PROGRESS`, and writes no resolution audit entry.
* **Final State:**
  * `T-1` is persisted in `CLOSED` state with complete audit trail (`OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED`) and `overdue = false`.

---

### Scenario 2: Unauthorized Transition and Invalid State Jump
* **Linked Requirements:** UR-03, SR-04, SR-05, NFR-03
* **Initial Conditions:**
  * Ticket `T-2` (Category `NETWORK`, Priority `CRITICAL`) is in `OPEN` state, created by `student1`.
  * Another technician `tech2` and another requester `student2` exist.
* **Normal / Attempted Flow & Exceptions:**
  1. `student1` attempts to transition `T-2` directly from `OPEN` to `CLOSED`.
     * **Exception Outcome:** System rejects with HTTP `409 Conflict` (`INVALID_STATE_TRANSITION`). `T-2` remains `OPEN`.
  2. `tech2` attempts to assign `T-2` to themselves (`OPEN → ASSIGNED`).
     * **Exception Outcome:** System rejects with HTTP `403 Forbidden` (`UNAUTHORIZED_TRANSITION`) because only `MANAGER` can assign tickets. `T-2` remains `OPEN`.
  3. `mgr1` assigns `T-2` to `tech1` (`OPEN → ASSIGNED`).
  4. `tech2` (not the assignee) attempts to move `T-2` to `IN_PROGRESS`.
     * **Exception Outcome:** System rejects with HTTP `403 Forbidden` (`UNAUTHORIZED_TRANSITION`). `T-2` remains `ASSIGNED` to `tech1`.
* **Final State:**
  * `T-2` remains `ASSIGNED` to `tech1` with zero unauthorized state mutations.

---

### Scenario 3: Reopening Limit Boundary, SLA Deadline Boundary & Concurrent Activity
* **Linked Requirements:** UR-04, UR-05, SR-07, SR-08, SR-09, NFR-02
* **Initial Conditions:**
  * Ticket `T-3` (Priority `CRITICAL`, +2h SLA) was created at `2026-12-01T10:00:00Z` (`slaDeadline = 2026-12-01T12:00:00Z`).
  * `T-3` has already been reopened twice (`reopenCount = 2`) and is currently `IN_PROGRESS` assigned to `tech1`.
* **Normal & Boundary Flow:**
  1. **Exact SLA Boundary:** At `2026-12-01T12:00:00Z` (`now == slaDeadline`), Manager queries `T-3` / dashboard → `overdue = false`.
  2. **Past SLA Boundary:** At `2026-12-01T12:00:01Z` (`now > slaDeadline`), Manager queries `T-3` / dashboard → `overdue = true`.
  3. `tech1` resolves `T-3` with valid resolution note at `12:05:00Z` → status becomes `RESOLVED`, `overdue` becomes `false`.
  4. **Reopen Limit Boundary:** `student1` attempts to reopen `T-3` (`RESOLVED → REOPENED`). Because `reopenCount == 2`, system rejects with HTTP `409 Conflict` (`REOPEN_LIMIT_EXCEEDED`).
* **Concurrent Activity:**
  * While `mgr1` queries `GET /api/dashboard` concurrently with `tech1` transitioning `T-3` from `IN_PROGRESS` to `RESOLVED`, the system handles both requests safely without corrupted counts or partial state (transactional persistence with optimistic locking/version check prevents conflicting simultaneous status updates on `T-3`).
* **Final State:**
  * `T-3` stays `RESOLVED` with `reopenCount = 2`; dashboard reflects accurate status and overdue counts.

---

## 2. Acceptance Criteria for Week 2–4 Work Items (Given–When–Then)

### `IT-10` — Ticket Creation & Validation (SR-01, SR-02)
* **AC-10.1 (Valid Creation):** Given a valid title (`"Lab PC fails to boot"`), description (`"PC #12 in Lab C shows blue screen on startup"`), category `HARDWARE`, and priority `MEDIUM`, when `POST /api/tickets` is called, then the system returns `201 Created`, assigns a unique ID, sets status `OPEN`, `reopenCount = 0`, and computes `slaDeadline = createdAt + 24h`.
* **AC-10.2 (Invalid Boundary):** Given a title with 2 characters (`"PC"`), when `POST /api/tickets` is called, then the system returns `400 Bad Request` and persists no ticket.

### `IT-13` — State Machine & Role Permissions (SR-03, SR-04, SR-05, SR-06)
* **AC-13.1 (Invalid Jump):** Given a ticket in `OPEN` state, when a `MANAGER` requests transition to `RESOLVED`, then the system returns `409 Conflict` (`INVALID_STATE_TRANSITION`) and keeps status `OPEN`.
* **AC-13.2 (Missing Resolution Note):** Given a ticket in `IN_PROGRESS` assigned to `tech1`, when `tech1` requests transition to `RESOLVED` with note `"fixed"`, then the system returns `400 Bad Request` (`RESOLUTION_NOTE_REQUIRED`) and keeps status `IN_PROGRESS`.
* **AC-13.3 (Unauthorized Technician):** Given a ticket in `ASSIGNED` state assigned to `tech1`, when `tech2` requests transition to `IN_PROGRESS`, then the system returns `403 Forbidden` and keeps status `ASSIGNED`.

### `IT-16` — Reopening Limit (SR-07)
* **AC-16.1 (Allowed Reopen):** Given a `RESOLVED` ticket owned by `student1` with `reopenCount = 1`, when `student1` requests `REOPENED`, then the system returns `200 OK`, transitions status to `REOPENED`, and updates `reopenCount = 2`.
* **AC-16.2 (Limit Reached):** Given a `RESOLVED` ticket owned by `student1` with `reopenCount = 2`, when `student1` requests `REOPENED`, then the system returns `409 Conflict` (`REOPEN_LIMIT_EXCEEDED`), keeps status `RESOLVED`, and leaves `reopenCount = 2`.

### `IT-19` (Week 3) — SLA Deadline Evaluation (SR-08, SR-09)
* **AC-19.1 (Exact Boundary):** Given a `CRITICAL` ticket created at `10:00:00Z` (`slaDeadline = 12:00:00Z`) in `IN_PROGRESS` state, when the injected UTC `Clock` is `12:00:00Z`, then `overdue` is `false`.
* **AC-19.2 (1 Second Overdue):** Given the same ticket when the injected UTC `Clock` is `12:00:01Z`, then `overdue` is `true`.
