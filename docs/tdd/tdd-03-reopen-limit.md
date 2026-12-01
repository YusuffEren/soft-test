# TDD Cycle #3 Evidence — Ticket Reopening Limit (`IT-16`)

* **Author:** Buğra
* **Work Item:** `IT-16`
* **Linked Requirements:** `SR-07`, `UR-04`, `CONF-01`, Acceptance Criteria `AC-16.1`, `AC-16.2`, Decision Table rules `R7`, `R8`, `R9`
* **Branch:** `feat/IT-16-reopen-limit`
* **Test Class:** `src/test/java/edu/university/helpdesk/domain/TicketReopenLimitTest.java`

---

## 1. RED Phase
* **Commit:** `8c7c9b6` — `IT-16 [RED]: Add failing JUnit 5 tests for ticket reopening limit (SR-07)`
* **Command:** `./mvnw --batch-mode test -Dtest=TicketReopenLimitTest`
* **Why This Failure Demonstrates Missing Behavior:** The new `ReopenLimitExceededException` type and the 7 tests compiled cleanly. 6 tests failed at runtime as assertion failures (not compilation or environment errors) because the `IT-13` state machine already allowed `RESOLVED → REOPENED` but never incremented `reopenCount` and never enforced the `reopenCount < 2` guard. The 7th test (`nonOwnerRequesterCannotReopenAndCountIsUnchanged`, rule `R9`) passed in RED because owner authorization was already delivered by `IT-13` (`SR-05`); it is kept as a regression guard for the reopen path.
* **Captured Failure Output:**
```text
[INFO] Running edu.university.helpdesk.domain.TicketReopenLimitTest
[ERROR] Tests run: 7, Failures: 6, Errors: 0, Skipped: 0, Time elapsed: 0.080 s <<< FAILURE! -- in edu.university.helpdesk.domain.TicketReopenLimitTest
[ERROR] Failures:
[ERROR]   TicketReopenLimitTest.fullCycleAllowsExactlyTwoReopeningsThenRejectsThird:134
 expected: 2  but was: 0
[ERROR]   TicketReopenLimitTest.managerCanReopenResolvedTicketAndIncrementsCount:90
 expected: 1  but was: 0
[ERROR]   TicketReopenLimitTest.managerOverrideStillRespectsReopenLimit:120
Expecting code to raise a throwable.
[ERROR]   TicketReopenLimitTest.ownerFirstReopenMovesResolvedToReopenedAndIncrementsCount:80
 expected: 1  but was: 0
[ERROR]   TicketReopenLimitTest.secondReopenIsAllowedAndBringsCountToTwo:101
 expected: 2  but was: 1
[ERROR]   TicketReopenLimitTest.thirdReopenIsRejectedAndKeepsResolvedStateAndCount:109
Expecting code to raise a throwable.
[ERROR] Tests run: 7, Failures: 6, Errors: 0, Skipped: 0
[ERROR] BUILD FAILURE
```

---

## 2. GREEN Phase
* **Commit:** `2c163f0` — `IT-16 [GREEN]: Enforce max 2 reopenings rule and increment reopenCount (SR-07)`
* **Command:** `./mvnw --batch-mode clean verify`
* **Change Summary:** Added the package-private `Ticket.markReopened()` mutator (increments `reopenCount` and sets status `REOPENED`) and a `RESOLVED → REOPENED` branch in `TicketLifecycleService.transition(...)` that throws `ReopenLimitExceededException` (`REOPEN_LIMIT_EXCEEDED`) when `reopenCount >= 2`. The guard runs after the state-machine and authorization checks, so an unauthorized actor still gets `UNAUTHORIZED_TRANSITION` (`R9`, reopen count is "don't care"), and a rejected reopen leaves both status and `reopenCount` unchanged (`AC-16.2`). The `MANAGER` supervisory override is still subject to the limit, as the Decision Table note requires.
* **Captured Passing Output:**
```text
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.TicketReopenLimitTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.TicketCreationTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0 -- in edu.university.helpdesk.domain.TicketLifecycleTest
[INFO] Tests run: 25, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 3. REFACTOR Phase
* **Commit:** `b986f56` — `IT-16 [REFACTOR]: Extract MAX_REOPEN_COUNT constant and clean up reopen guard`
* **Command:** `./mvnw --batch-mode clean verify`
* **Refactoring Rationale:** Replaced the magic number `2` with the public constant `TicketLifecycleService.MAX_REOPEN_COUNT` (`CONF-01` policy value in one place) and extracted the inline check into an `ensureReopenLimitNotReached(...)` helper, matching the existing guard style (`ensureValidTransition`, `ensureAuthorized`, `requireValidResolutionNote`). Behavior was unchanged.
* **Verification & JaCoCo Coverage (`edu.university.helpdesk.domain`):**
  * All **25/25** tests remained green (`BUILD SUCCESS`: 7 `TicketReopenLimitTest`, 11 `TicketLifecycleTest`, 6 `TicketCreationTest`, 1 `HelpDeskApplicationTests`).
  * Domain package line coverage: **150 / 155 lines (96.8%)** (`TicketLifecycleService`: 57/61, `Ticket`: 37/37, `TicketFactory`: 23/24, `TicketPriority`: 9/9, `TicketStatus`: 7/7, `TicketCategory`: 5/5, `UserRole`: 4/4, `ReopenLimitExceededException`: 2/2, `UnauthorizedTransitionException`: 2/2, `InvalidStateTransitionException`: 2/2, `TicketValidationException`: 2/2).

---

## 4. Notes
* The branch was created from `feat/IT-13-state-machine` (PR #2) because `IT-16` builds on `TicketLifecycleService`. Once PR #2 is merged into `main` with a merge commit, this branch merges cleanly.
* Local runs used JDK 26. JaCoCo 0.8.13 prints harmless "Unsupported class file major version 70" warnings while trying to instrument JDK-internal classes. Project classes (compiled with `--release 21`) are measured normally, and CI uses JDK 21.
