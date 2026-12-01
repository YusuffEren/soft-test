# TDD Cycle #6 Evidence — Service Dashboard Summary & Filtering (`IT-17`)

* **Author:** Buğra
* **Work Item:** `IT-17` (TDD #6)
* **Linked Requirements:** `SR-11`, `UR-06`, `SR-09` (overdue rule reused), Scenario 3 (dashboard counts)
* **Branch:** `feat/IT-17-rest-and-sequence`
* **Test Classes:** `src/test/java/edu/university/helpdesk/domain/ServiceDashboardTest.java` (domain), `src/test/java/edu/university/helpdesk/api/DashboardApiTest.java` (`GET /api/dashboard`)

## 0. Decisions Taken Before Coding (`OI-01`, `OI-03`)
* **`OI-01` (minutes rounding):** the dashboard counts tickets by the boolean `overdue` flag from `SlaEvaluationService` and does not show minutes, so truncation of `remainingOrOverdueMinutes` cannot change any dashboard number. A ticket 1 s past its deadline is counted as overdue (tested).
* **`OI-03` (late-resolved tickets):** `SR-11` v1.0 is implemented as written: `overdueCount` is the number of *currently* overdue tickets, so `RESOLVED`/`CLOSED` tickets are never counted. A "breached" (resolved-late) count is logged in `docs/srs.md` as a v1.1 requirement candidate.
* Every `TicketStatus` and `TicketPriority` value always appears in the result (with `0` when nothing matches), so clients never have to handle missing keys.

---

## 1. RED Phase
* **Commit:** `e774835` — `IT-17 TDD#6 [RED]: Add failing JUnit 5 tests for service dashboard summary and filtering (SR-11)`
* **Command:** `./mvnw --batch-mode test -Dtest='ServiceDashboardTest,DashboardApiTest'`
* **Why This Failure Demonstrates Missing Behavior:** `DashboardSummary` and a stub `ServiceDashboardService` (throwing `UnsupportedOperationException`) were added so the tests compile. All 6 domain tests fail inside the stub, and all 3 API tests fail because no `/api/dashboard` endpoint exists yet (`404`). These are runtime behavior failures, not compilation or environment errors.
* **Captured Failure Output:**
```text
[ERROR] Tests run: 3, Failures: 3, Errors: 0, Skipped: 0 <<< FAILURE! -- in edu.university.helpdesk.api.DashboardApiTest
[ERROR] Tests run: 6, Failures: 0, Errors: 6, Skipped: 0 <<< FAILURE! -- in edu.university.helpdesk.domain.ServiceDashboardTest
[ERROR]   DashboardApiTest.dashboardAppliesPriorityFilter:56 Status expected:<200> but was:<404>
[ERROR]   DashboardApiTest.dashboardSummarizesStoredTickets:41 Status expected:<200> but was:<404>
[ERROR]   DashboardApiTest.unknownFilterValueReturns400:64 Status expected:<400> but was:<404>
[ERROR]   ServiceDashboardTest.combinedStatusAndPriorityFilters:131 » UnsupportedOperation Service dashboard not yet implemented
[ERROR]   ServiceDashboardTest.emptyRepositoryReportsZeroForEveryStatusAndPriority:53 » UnsupportedOperation Service dashboard not yet implemented
[ERROR]   ServiceDashboardTest.groupsTicketsByStatusAndPriority:68 » UnsupportedOperation Service dashboard not yet implemented
[ERROR]   ServiceDashboardTest.overdueCountsOnlyActiveTicketsStrictlyPastDeadline:92 » UnsupportedOperation Service dashboard not yet implemented
[ERROR]   ServiceDashboardTest.priorityFilterRestrictsAllCounts:118 » UnsupportedOperation Service dashboard not yet implemented
[ERROR]   ServiceDashboardTest.statusFilterRestrictsAllCounts:104 » UnsupportedOperation Service dashboard not yet implemented
[ERROR] Tests run: 9, Failures: 3, Errors: 6, Skipped: 0
[ERROR] BUILD FAILURE
```

---

## 2. GREEN Phase
* **Commit:** `aee24a8` — `IT-17 TDD#6 [GREEN]: Implement service dashboard counts, overdue total and filters (SR-11)`
* **Command:** `./mvnw --batch-mode clean verify`
* **Change Summary:** `ServiceDashboardService.summarize(status, priority)` reads all tickets from the `TicketRepository` port, applies the optional filters (a `null` filter means "all"), counts per status and per priority into zero-filled `EnumMap`s, and counts overdue tickets by calling `SlaEvaluationService.evaluate(...)`. Reusing the `SR-09` service means the dashboard and the ticket detail view always agree. `DashboardController` exposes it as `GET /api/dashboard?status=&priority=`, and an unknown filter value returns `400 VALIDATION_ERROR`.
* **Captured Passing Output:**
```text
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.api.TicketApiTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.api.DashboardApiTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.TicketReopenLimitTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.ServiceDashboardTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.TicketAuditTrailTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.TicketCreationTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.TicketLifecycleTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.SlaEvaluationTest
[INFO] Tests run: 61, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 3. REFACTOR Phase
* **Commit:** `fa58cc8` — `IT-17 TDD#6 [REFACTOR]: Extract countBy/matches helpers and return unmodifiable dashboard maps`
* **Command:** `./mvnw --batch-mode clean verify`
* **Refactoring Rationale:** The two near-identical counting loops became one generic `countBy(tickets, enumType, attribute)` helper, and the two filter lambdas became one `matches(filter, attribute)` predicate. The overdue count is now a separate stream step. The returned maps are wrapped as unmodifiable so a `DashboardSummary` cannot be changed after it is built. Behavior is unchanged.
* **Verification & JaCoCo Coverage:**
  * All **61/61** tests remained green (`BUILD SUCCESS`).
  * `ServiceDashboardService`: **21/21** lines; `DashboardController`: 4/4; `DashboardSummary`: 1/1.
  * Domain package line coverage (`edu.university.helpdesk.domain`): **225 / 229 lines (98.3%)**. All project classes: **302 / 309 (97.7%)**.

---

## 4. Notes
* The REST endpoints for tickets (`POST /api/tickets`, `GET /api/tickets/{id}`, `PATCH /api/tickets/{id}/status`) and the error mapping (`OI-04`, `OI-05`) were delivered in the preceding commit `bb2f865` with `TicketApiTest` (11 tests). They are not part of this TDD cycle.
* The dashboard reads tickets through the `TicketRepository` port. It currently scans the in-memory adapter; the JPA adapter should replace this with grouped `COUNT` queries once PostgreSQL is in place (`NFR-01`: ≤ 200 ms for 1,000 tickets).
* Local runs used JDK 26 (JaCoCo prints harmless warnings for JDK-internal classes). CI uses JDK 21.
