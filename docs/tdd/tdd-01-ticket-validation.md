# TDD Cycle #1 Evidence — Ticket Creation & Validation (`IT-10`)

* **Author:** Yusuf
* **Work Item:** `IT-10`
* **Linked Requirements:** `SR-01`, `SR-02`, `SR-08`
* **Branch:** `feat/IT-10-ticket-validation`
* **Test Class:** `src/test/java/edu/university/helpdesk/domain/TicketCreationTest.java`

---

## 1. RED Phase
* **Commit:** `6fec117` — `IT-10 [RED]: Add failing JUnit 5 tests for ticket creation and validation (SR-01, SR-02)`
* **Command:** `.\mvnw.cmd --batch-mode test -Dtest=TicketCreationTest`
* **Why This Failure Demonstrates Missing Behavior:** The test suite compiled cleanly against the domain types (`Ticket`, `TicketFactory`, `TicketValidationException`) and failed at runtime inside JUnit 5 because `TicketFactory.create(...)` did not yet validate inputs or construct a `Ticket` with initial `OPEN` status and UTC SLA deadline. This is a behavioral failure, not an environment or syntax error.
* **Captured Failure Output:**
```text
[INFO] Running edu.university.helpdesk.domain.TicketCreationTest
[ERROR] Tests run: 6, Failures: 4, Errors: 2, Skipped: 0, Time elapsed: 0.226 s <<< FAILURE! -- in edu.university.helpdesk.domain.TicketCreationTest
[ERROR] Failures:
[ERROR]   TicketCreationTest.rejectsBlankOrShortDescription:85
Expecting actual throwable to be an instance of:
  edu.university.helpdesk.domain.TicketValidationException
but was:
  java.lang.UnsupportedOperationException: Ticket creation not yet implemented
[ERROR]   TicketCreationTest.rejectsNullCategoryOrPriorityOrRequester:98 ...
[ERROR]   TicketCreationTest.rejectsTitleLongerThan120Characters:72 ...
[ERROR]   TicketCreationTest.rejectsTitleShorterThan3Characters:58 ...
[ERROR] Errors:
[ERROR]   TicketCreationTest.acceptsExactMinimumBoundaryLengths:124 UnsupportedOperation Ticket creation not yet implemented
[ERROR]   TicketCreationTest.createsValidTicketWithOpenStatusZeroReopensAndSlaDeadline:29 UnsupportedOperation Ticket creation not yet implemented
[ERROR] Tests run: 6, Failures: 4, Errors: 2, Skipped: 0
[ERROR] BUILD FAILURE
```

---

## 2. GREEN Phase
* **Commit:** `ece9695` — `IT-10 [GREEN]: Implement ticket creation and validation rules (SR-01, SR-02)`
* **Command:** `.\mvnw.cmd --batch-mode clean verify`
* **Change Summary:** Implemented title (3–120 chars), description (10–1000 chars), category, priority, and requester validation plus initial `OPEN` status, `reopenCount = 0`, and priority-based SLA deadline calculation using the injected `Clock`.
* **Captured Passing Output:**
```text
[INFO] Running edu.university.helpdesk.domain.TicketCreationTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.299 s -- in edu.university.helpdesk.domain.TicketCreationTest
[INFO] Running edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 6.491 s -- in edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 3. REFACTOR Phase
* **Commit:** `2b961dc` — `IT-10 [REFACTOR]: Extract validation helpers and move SLA duration to TicketPriority`
* **Command:** `.\mvnw.cmd --batch-mode clean verify`
* **Refactoring Rationale:** Moved the SLA duration mapping from a `switch` expression in `TicketFactory` directly onto `TicketPriority.slaDuration()` for stronger domain cohesion, replaced magic numbers with named constants (`MIN_TITLE_LENGTH`, `MAX_TITLE_LENGTH`, `MIN_DESCRIPTION_LENGTH`, `MAX_DESCRIPTION_LENGTH`), and extracted reusable `requireLengthInRange`, `requireNonBlank`, and `requireNonNull` helpers.
* **Verification & JaCoCo Coverage (`edu.university.helpdesk.domain`):**
  * All **7/7** tests remained green (`BUILD SUCCESS`).
  * Domain package line coverage: **68 / 69 lines (98.6%)** (`TicketFactory`: 23/24, `Ticket`: 22/22, `TicketPriority`: 9/9, `TicketStatus`: 7/7, `TicketCategory`: 5/5, `TicketValidationException`: 2/2).
