# TDD Cycle #4 Evidence — Deterministic UTC SLA Deadline Evaluation (`IT-19`)

* **Author:** Yusuf
* **Work Item:** `IT-19`
* **Linked Requirements:** `UR-05`, `SR-08`, `SR-09`, `NFR-02`, Form-Based Specification #2, Acceptance Criteria `AC-19.1`, `AC-19.2`
* **Branch:** `feat/IT-19-sla-deadline`
* **Test Class:** `src/test/java/edu/university/helpdesk/domain/SlaEvaluationTest.java`

---

## 1. RED Phase
* **Commit:** `8f29094` — `IT-19 [RED]: Add failing JUnit 5 tests for SLA deadline evaluation (SR-08, SR-09, NFR-02)`
* **Command:** `.\mvnw.cmd --batch-mode test -Dtest=SlaEvaluationTest`
* **Why This Failure Demonstrates Missing Behavior:** `SlaEvaluation`, `SlaEvaluationService`, and the 7 JUnit 5 tests compiled cleanly against Java 21. All 7 tests failed at runtime because `SlaEvaluationService.evaluate(Ticket)` did not yet check null tickets, stopped SLA states (`RESOLVED`/`CLOSED`), or the strict UTC boundary (`now > slaDeadline` vs. `now == slaDeadline`).
* **Captured Failure Output:**
```text
[INFO] Running edu.university.helpdesk.domain.SlaEvaluationTest
[ERROR] Tests run: 7, Failures: 1, Errors: 6, Skipped: 0, Time elapsed: 0.453 s <<< FAILURE! -- in edu.university.helpdesk.domain.SlaEvaluationTest
[ERROR] Failures:
[ERROR]   SlaEvaluationTest.rejectsNullTicketWithIllegalArgumentException:113
Expecting actual throwable to be an instance of:
  java.lang.IllegalArgumentException
but was:
  java.lang.UnsupportedOperationException: SLA evaluation not yet implemented
[ERROR] Errors:
[ERROR]   SlaEvaluationTest.activeTicketAtExactDeadlineBoundaryIsStillOnTime:54 UnsupportedOperation SLA evaluation not yet implemented
[ERROR]   SlaEvaluationTest.activeTicketBeforeDeadlineIsNotOverdueWithPositiveRemainingMinutes:41 UnsupportedOperation SLA evaluation not yet implemented
[ERROR]   SlaEvaluationTest.activeTicketFortyFiveMinutesPastDeadlineReportsNegativeMinutes:87 UnsupportedOperation SLA evaluation not yet implemented
[ERROR]   SlaEvaluationTest.activeTicketOneMillisecondPastDeadlineIsOverdue:77 UnsupportedOperation SLA evaluation not yet implemented
[ERROR]   SlaEvaluationTest.activeTicketOneSecondPastDeadlineIsOverdue:66 UnsupportedOperation SLA evaluation not yet implemented
[ERROR]   SlaEvaluationTest.resolvedAndClosedTicketsStopSlaClockEvenPastDeadline:98 UnsupportedOperation SLA evaluation not yet implemented
[ERROR] Tests run: 7, Failures: 1, Errors: 6, Skipped: 0
[ERROR] BUILD FAILURE
```

---

## 2. GREEN Phase
* **Commit:** `9e4310d` — `IT-19 [GREEN]: Implement deterministic UTC SLA deadline evaluation (SR-08, SR-09)`
* **Command:** `.\mvnw.cmd --batch-mode clean verify`
* **Change Summary:** Implemented `SlaEvaluationService.evaluate(Ticket)` using the injected `java.time.Clock` (UTC): rejects null tickets with `IllegalArgumentException`, returns non-overdue `0` minutes when status is `RESOLVED` or `CLOSED`, and evaluates `now.isAfter(deadline)` with `Duration.between(now, deadline).toMinutes()` for active tickets.
* **Captured Passing Output:**
```text
[INFO] Running edu.university.helpdesk.domain.SlaEvaluationTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.363 s -- in edu.university.helpdesk.domain.SlaEvaluationTest
[INFO] Running edu.university.helpdesk.domain.TicketCreationTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.114 s -- in edu.university.helpdesk.domain.TicketCreationTest
[INFO] Running edu.university.helpdesk.domain.TicketLifecycleTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.094 s -- in edu.university.helpdesk.domain.TicketLifecycleTest
[INFO] Running edu.university.helpdesk.domain.TicketReopenLimitTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.029 s -- in edu.university.helpdesk.domain.TicketReopenLimitTest
[INFO] Running edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 9.287 s -- in edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 34, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 3. REFACTOR Phase
* **Commit:** `e5e4830` — `IT-19 [REFACTOR]: Add TicketStatus.isSlaStopped() and SlaEvaluation.stopped() factory`
* **Command:** `.\mvnw.cmd --batch-mode clean verify`
* **Refactoring Rationale:** Moved the SLA-stopped predicate (`RESOLVED || CLOSED`) onto `TicketStatus.isSlaStopped()` so status semantics stay cohesive on the enum, and introduced `SlaEvaluation.stopped(Instant)` to make the stopped-clock return path self-documenting.
* **Verification & JaCoCo Coverage (`edu.university.helpdesk.domain`):**
  * All **34/34** tests remained green (`BUILD SUCCESS`).
  * `SlaEvaluationService`: **12/12 lines (100%)**, **4/4 branches (100%)**.
  * `SlaEvaluation`: **2/2 lines (100%)**.
  * `TicketStatus`: **8/8 lines (100%)**, **4/4 branches (100%)**.
  * `TicketFactory`: **24/24 lines (100%)** (including follow-up boundary tests from Alper's PR #1 review in commit `52a8523`).
  * Overall `edu.university.helpdesk.domain` line coverage: **166 / 170 lines (97.6%)**.
