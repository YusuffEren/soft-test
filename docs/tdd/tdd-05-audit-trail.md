# TDD Cycle #5 Evidence — Status Transition Audit Trail (`IT-14`)

* **Author:** Alper
* **Work Item:** `IT-14` (TDD #5)
* **Linked Requirements:** `SR-10` (audit-recording half), Form-Based Specification #1 postconditions & exception outcomes, Scenario 1 final state and exception flow, `NFR-02`
* **Branch:** `feat/IT-14-srs-and-integration`
* **Test Class:** `src/test/java/edu/university/helpdesk/domain/TicketAuditTrailTest.java`
* **Scope note:** `SR-10` has two halves: (a) *record* an immutable audit entry `(ticketId, from, to, actorId, actorRole, timestamp, note)` for every status transition, and (b) *persist* tickets and entries so they survive restarts. This cycle implements (a) in the domain layer behind an `AuditTrail` port with an `InMemoryAuditTrail` adapter. Part (b), a JPA/PostgreSQL adapter plus integration tests, is deferred to the persistence work item (Buğra's Docker/PostgreSQL card and the integration tests planned for Week 3).

---

## 1. RED Phase
* **Commit:** `acd749f` — `IT-14 TDD#5 [RED]: Add failing JUnit 5 tests for status transition audit trail (SR-10)`
* **Command:** `.\mvnw.cmd --batch-mode test -Dtest=TicketAuditTrailTest`
* **What was added:** `AuditEntry` record, `AuditTrail` interface, a stub `InMemoryAuditTrail` whose methods threw `UnsupportedOperationException`, a new `TicketLifecycleService(Clock, AuditTrail)` constructor (the existing `()` and `(Clock)` constructors are kept), and 7 tests:
  1. Scenario 1 lifecycle (`OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED`) records 4 entries in order with correct from/to, actor, role and clock timestamps (a mutable UTC test clock advanced between steps).
  2. Resolution entry stores the trimmed note; assignment entry records the assignee.
  3. Reopen is recorded with its optional reason note.
  4. Rejected transitions (invalid jump, unauthorized assign, short resolution note) write **no** entry.
  5. A reopen rejected by the `SR-07` limit writes no entry.
  6. Entries are isolated per ticket and the returned list is read-only.
  7. `AuditEntry` rejects missing mandatory fields.
* **Why this failure demonstrates missing behaviour:** the suite compiled cleanly against Java 21. It failed at runtime because the trail was a stub and `AuditEntry` had no field guards. This is a behavioural failure, not a compilation or environment error.
* **Captured Failure Output:**
```text
[INFO] Running edu.university.helpdesk.domain.TicketAuditTrailTest
[ERROR] Tests run: 7, Failures: 1, Errors: 6, Skipped: 0, Time elapsed: 0.375 s <<< FAILURE! -- in edu.university.helpdesk.domain.TicketAuditTrailTest
[ERROR] Failures:
[ERROR]   TicketAuditTrailTest.auditEntryRejectsMissingMandatoryFields:175
Expecting code to raise a throwable.
[ERROR] Errors:
[ERROR]   TicketAuditTrailTest.entriesAreIsolatedPerTicketAndReturnedListIsReadOnly:163 » UnsupportedOperation Audit trail not yet implemented
[ERROR]   TicketAuditTrailTest.rejectedReopenBeyondLimitWritesNoAuditEntry:147 » UnsupportedOperation Audit trail not yet implemented
[ERROR]   TicketAuditTrailTest.rejectedTransitionsWriteNoAuditEntry:127 » UnsupportedOperation Audit trail not yet implemented
[ERROR]   TicketAuditTrailTest.reopenIsRecordedWithOptionalReasonNote:111->lastEntry:193 » UnsupportedOperation Audit trail not yet implemented
[ERROR]   TicketAuditTrailTest.resolutionEntryCarriesTrimmedNoteAndAssignmentEntryRecordsAssignee:97 » UnsupportedOperation Audit trail not yet implemented
[ERROR]   TicketAuditTrailTest.scenario1FullLifecycleRecordsOneEntryPerTransitionInOrder:71 » UnsupportedOperation Audit trail not yet implemented
[ERROR] Tests run: 7, Failures: 1, Errors: 6, Skipped: 0
[ERROR] BUILD FAILURE
```

---

## 2. GREEN Phase
* **Commit:** `5496e4d` — `IT-14 TDD#5 [GREEN]: Record immutable audit entries on every successful status transition (SR-10)`
* **Command:** `.\mvnw.cmd --batch-mode clean verify`
* **Change Summary:**
  * `AuditEntry` compact constructor requires `ticketId`, `fromStatus`, `toStatus`, `actorRole` and `timestamp`. `actorId` and `note` may be null.
  * `InMemoryAuditTrail` keeps an append-only list, is thread-safe via `synchronized`, and returns an unmodifiable per-ticket view.
  * `TicketLifecycleService.assign(...)` and `transition(...)` append one entry **after** every guard has passed and the ticket has been mutated. The timestamp comes from the injected `Clock`.
* **Captured Passing Output:**
```text
[INFO] Running edu.university.helpdesk.domain.SlaEvaluationTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.231 s -- in edu.university.helpdesk.domain.SlaEvaluationTest
[INFO] Running edu.university.helpdesk.domain.TicketAuditTrailTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.077 s -- in edu.university.helpdesk.domain.TicketAuditTrailTest
[INFO] Running edu.university.helpdesk.domain.TicketCreationTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.021 s -- in edu.university.helpdesk.domain.TicketCreationTest
[INFO] Running edu.university.helpdesk.domain.TicketLifecycleTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.022 s -- in edu.university.helpdesk.domain.TicketLifecycleTest
[INFO] Running edu.university.helpdesk.domain.TicketReopenLimitTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.013 s -- in edu.university.helpdesk.domain.TicketReopenLimitTest
[INFO] Running edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 4.222 s -- in edu.university.helpdesk.HelpDeskApplicationTests
[INFO] Tests run: 41, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 3. REFACTOR Phase
* **Commit:** `26662de` — `IT-14 TDD#5 [REFACTOR]: Extract recordTransition and normalizeOptionalNote helpers in lifecycle service`
* **Command:** `.\mvnw.cmd --batch-mode clean verify`
* **Refactoring Rationale:** GREEN had three near-identical `auditTrail.append(new AuditEntry(...))` blocks and a repeated `note == null || note.isBlank() ? null : note.trim()` expression. The refactor makes three changes:
  * The `RESOLVED`, `REOPENED` and default branches now form a single `switch` that only mutates the ticket.
  * The `Clock` is read once per transition.
  * A single `recordTransition(...)` call appends the entry after the switch. Its Javadoc documents the "guards first, record last" invariant that keeps rejected attempts out of the trail.
* **Verification & JaCoCo Coverage (`edu.university.helpdesk.domain`):**
  * All **41/41** tests remained green (`BUILD SUCCESS`).
  * `AuditEntry`: **7/7 lines (100%)**.
  * `InMemoryAuditTrail`: **7/7 lines (100%)**.
  * `TicketLifecycleService`: **69/73 lines (94.5%)**, **34/38 branches**.
  * Overall `edu.university.helpdesk.domain` line coverage: **192 / 196 lines (98.0%)**, above the `OR-02` threshold of 80%.

---

## 4. Decisions & Open Points Raised by This Cycle
* **Rejected attempts are not audited.** Form-Based Spec #1 lists "no state change" for every exception outcome, and Scenario 1 says a rejected resolve "writes no resolution audit entry". `docs/01-proposal.md` (scenario `T-104`) instead expects "an audit entry of the rejected attempt". This cycle follows the specification. The conflict is logged as `CONF-03` in `docs/srs.md` for the team to confirm, and a separate *security event log* for rejected attempts is a candidate if the client wants one.
* **Assignment note:** the `OPEN → ASSIGNED` entry stores `"Assigned to <assigneeId>"` as its note, because `AuditEntry` has no dedicated assignee field in `SR-10`.
* **Local environment:** the cycle was run locally with OpenJDK 24.0.1 compiling with `--release 21` (`maven.compiler.release=21`). CI runs on JDK 21.
