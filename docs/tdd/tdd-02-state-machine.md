# TDD Cycle #2 Evidence — Ticket State Machine & Role Permissions (`IT-13`)

* **Author:** Alper
* **Work Item:** `IT-13`
* **Linked Requirements:** `SR-03`, `SR-04`, `SR-05`, `SR-06`, `NFR-03`
* **Branch:** `feat/IT-13-state-machine`
* **Test Class:** `src/test/java/edu/university/helpdesk/domain/TicketLifecycleTest.java`

---

## 1. RED Phase
* **Commit:** `f79d11c` — `IT-13 [RED]: Add failing JUnit 5 tests for ticket state machine and role permissions (SR-03..SR-06)`
* **Command:** `.\mvnw.cmd --batch-mode test -Dtest=TicketLifecycleTest`
* **Why This Failure Demonstrates Missing Behavior:** The test suite compiled cleanly against the new domain types (`UserRole`, `UnauthorizedTransitionException`, `InvalidStateTransitionException`, `TicketLifecycleService`, and `Ticket` getters) and failed at runtime inside JUnit 5 because `TicketLifecycleService.assign(...)` and `transition(...)` threw `UnsupportedOperationException` instead of enforcing the state machine, role/ownership rules, and resolution note guard. This is a genuine behavioral failure, not a compilation or environment error.
* **Captured Failure Output:**
```text
[INFO] Running edu.university.helpdesk.domain.TicketLifecycleTest
[ERROR] Tests run: 10, Failures: 3, Errors: 7, Skipped: 0, Time elapsed: 0.356 s <<< FAILURE! -- in edu.university.helpdesk.domain.TicketLifecycleTest
[ERROR] Failures:
[ERROR]   TicketLifecycleTest.assignRejectsBlankAssigneeId:69
Expecting actual throwable to be an instance of:
  edu.university.helpdesk.domain.TicketValidationException
but was:
  java.lang.UnsupportedOperationException: Ticket lifecycle transitions not yet implemented
[ERROR]   TicketLifecycleTest.rejectsInvalidStateJumpsAndPreservesExistingState:122
Expecting actual throwable to be an instance of:
  edu.university.helpdesk.domain.InvalidStateTransitionException
but was:
  java.lang.UnsupportedOperationException: Ticket lifecycle transitions not yet implemented
[ERROR]   TicketLifecycleTest.requesterAndTechnicianCannotAssignOpenTicket:54
Expecting actual throwable to be an instance of:
  edu.university.helpdesk.domain.UnauthorizedTransitionException
but was:
  java.lang.UnsupportedOperationException: Ticket lifecycle transitions not yet implemented
[ERROR] Errors:
[ERROR]   TicketLifecycleTest.acceptsExactTenCharacterResolutionNoteAndManagerCanClose:216 UnsupportedOperation Ticket lifecycle transitions not yet implemented
[ERROR]   TicketLifecycleTest.allowsReopenByOwnerAndResumeByAssignedTechnician:100 UnsupportedOperation Ticket lifecycle transitions not yet implemented
[ERROR]   TicketLifecycleTest.allowsValidLifecycleFlowFromOpenToClosed:78 UnsupportedOperation Ticket lifecycle transitions not yet implemented
[ERROR]   TicketLifecycleTest.managerCanAssignOpenTicketToTechnician:43 UnsupportedOperation Ticket lifecycle transitions not yet implemented
[ERROR]   TicketLifecycleTest.nonOwnerRequesterCannotReopenOrCloseAnotherUsersTicket:172 UnsupportedOperation Ticket lifecycle transitions not yet implemented
[ERROR]   TicketLifecycleTest.otherTechnicianCannotStartOrResolveAnotherTechniciansTicket:150 UnsupportedOperation Ticket lifecycle transitions not yet implemented
[ERROR]   TicketLifecycleTest.rejectsMissingBlankOrShortResolutionNoteAndKeepsInProgress:194 UnsupportedOperation Ticket lifecycle transitions not yet implemented
[INFO] Tests run: 10, Failures: 3, Errors: 7, Skipped: 0
[INFO] BUILD FAILURE
```

---

## 2. GREEN Phase
* **Commit:** `58a4e7e` — `IT-13 [GREEN]: Implement ticket state machine, role permissions, and resolution note guard`
* **Command:** `.\mvnw.cmd --batch-mode clean verify`
* **Change Summary:** Added controlled package-private state mutation methods (`assignTo`, `markResolved`, `updateStatus`) to `Ticket` and implemented `TicketLifecycleService` to enforce `MANAGER`-only `OPEN → ASSIGNED` assignment (`SR-03`), the allowed 6-transition state machine (`SR-04`), role + owner/assignee authorization (`SR-05`, `NFR-03`), and the mandatory trimmed ≥ 10-character resolution note guard on `IN_PROGRESS → RESOLVED` (`SR-06`) using the injected UTC `Clock`.
* **Captured Passing Output:**
```text
[INFO] Running edu.university.helpdesk.domain.TicketCreationTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.373 s -- in edu.university.helpdesk.domain.TicketCreationTest
[INFO] Running edu.university.helpdesk.domain.TicketLifecycleTest
[INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.049 s -- in edu.university.helpdesk.domain.TicketLifecycleTest
[INFO] Running edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 6.122 s -- in edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 3. REFACTOR Phase
* **Commit:** `d1c04d5` — `IT-13 [REFACTOR]: Clean up transition guards and role validation helpers`
* **Command:** `.\mvnw.cmd --batch-mode clean verify`
* **Refactoring Rationale:** Replaced the chained boolean transition check with a declarative `ALLOWED_TRANSITIONS` (`Map<TicketStatus, Set<TicketStatus>>`), extracted the `MIN_RESOLUTION_NOTE_LENGTH = 10` constant, and split guard logic into focused helper methods (`ensureValidTransition`, `ensureAuthorized`, `requireValidResolutionNote`, `requireNonBlankAssignee`) so upcoming `IT-16` (`reopenCount < 2`) can plug in cleanly. Also added cross-role unauthorized and non-`OPEN` assignment coverage to `TicketLifecycleTest`.
* **Verification & JaCoCo Coverage (`edu.university.helpdesk.domain`):**
  * All **18/18** tests remained green (`BUILD SUCCESS` — 6 `TicketCreationTest`, 11 `TicketLifecycleTest`, 1 `HelpDeskApplicationTests`).
  * Domain package line coverage: **138 / 143 lines (96.5%)** (`TicketLifecycleService`: 50/54, `Ticket`: 34/34, `TicketFactory`: 23/24, `TicketPriority`: 9/9, `TicketStatus`: 7/7, `TicketCategory`: 5/5, `UserRole`: 4/4, `UnauthorizedTransitionException`: 2/2, `InvalidStateTransitionException`: 2/2, `TicketValidationException`: 2/2).
