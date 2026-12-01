# UML Sequence Diagrams (`IT-17`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Buğra  
**Version:** 1.0 (matches the REST layer and domain services after TDD #6)  
**Linked Requirements:** `SR-03..SR-07`, `SR-09`, `SR-10`, `NFR-03`; Form-Based Spec #1; Decision Table `R1`, `R3`, `R5`, `R8`, `R9`

Participants are the real classes in `edu.university.helpdesk`. `TicketRepository` and `AuditTrail` are ports; today they are wired to the in-memory adapters (`DomainConfig`), and the JPA/PostgreSQL adapters will replace them without changing these interactions.

---

## 1. Normal Flow: Assign, Start, Resolve, Close (Scenario 1)

Each `PATCH /api/tickets/{id}/status` call follows the same path: load the ticket, run the guards, mutate the ticket, append one audit entry, save, and return the ticket with its SLA evaluation. The diagram shows the resolve step in full and the other steps in short form.

```mermaid
sequenceDiagram
    autonumber
    actor Tech as tech1 (TECHNICIAN)
    participant C as TicketController
    participant R as TicketRepository
    participant L as TicketLifecycleService
    participant T as Ticket
    participant A as AuditTrail
    participant S as SlaEvaluationService

    Note over Tech,S: Earlier steps along this same path: mgr1 PATCHes ASSIGNED with assigneeId tech1 (R1), then tech1 PATCHes IN_PROGRESS (R3)

    Tech->>C: PATCH /api/tickets/{id}/status<br/>{targetStatus: RESOLVED, actorId: tech1, actorRole: TECHNICIAN, note}
    C->>C: require targetStatus, actorRole, non-blank actorId (OI-05)
    C->>R: findById(id)
    R-->>C: Ticket (IN_PROGRESS, assignee tech1)
    C->>L: transition(ticket, RESOLVED, tech1, TECHNICIAN, note)
    L->>L: ensureValidTransition(IN_PROGRESS → RESOLVED) (SR-04)
    L->>L: ensureAuthorized: TECHNICIAN and actorId == assigneeId (SR-05, R5)
    L->>L: requireValidResolutionNote: trimmed length ≥ 10 (SR-06)
    L->>T: markResolved(note, clock.instant())
    L->>A: append(AuditEntry(id, IN_PROGRESS, RESOLVED, tech1, TECHNICIAN, now, note)) (SR-10)
    L-->>C: ticket (RESOLVED)
    C->>R: save(ticket)
    C->>S: evaluate(ticket)
    S-->>C: SlaEvaluation(overdue = false, SLA stopped)
    C-->>Tech: 200 OK + TicketResponse

    Note over Tech,S: Last step: student1 PATCHes CLOSED; the owner check passes (R11), the ticket becomes CLOSED and one more audit entry is appended
```

---

## 2. Failure Paths: Unauthorized Reopen and Reopen Limit (Scenario 3)

Two rejected `RESOLVED → REOPENED` requests. In both cases the exception is thrown **before** the ticket is mutated, so nothing is saved and no audit entry is written (`CONF-03`: only successful transitions are audited). `ApiExceptionHandler` turns the exception into the error code from Form-Based Spec #1.

```mermaid
sequenceDiagram
    autonumber
    actor Other as student2 (REQUESTER)
    actor Owner as student1 (REQUESTER, owner)
    participant C as TicketController
    participant R as TicketRepository
    participant L as TicketLifecycleService
    participant H as ApiExceptionHandler
    participant A as AuditTrail

    rect rgba(200, 120, 120, 0.12)
    Note over Other,A: (a) Non-owner requester — Decision Table R9
    Other->>C: PATCH /status {targetStatus: REOPENED, actorId: student2, actorRole: REQUESTER}
    C->>R: findById(id)
    R-->>C: Ticket (RESOLVED, requester student1, reopenCount 0)
    C->>L: transition(ticket, REOPENED, student2, REQUESTER, null)
    L->>L: ensureValidTransition(RESOLVED → REOPENED) ✓
    L->>L: ensureAuthorized: actorId ≠ requesterId ✗
    L--xC: UnauthorizedTransitionException
    C--xH: exception propagates
    H-->>Other: 403 Forbidden {code: UNAUTHORIZED_TRANSITION}
    end

    rect rgba(200, 160, 80, 0.12)
    Note over Owner,A: (b) Third reopen by the owner — Decision Table R8, AC-16.2
    Owner->>C: PATCH /status {targetStatus: REOPENED, actorId: student1, actorRole: REQUESTER}
    C->>R: findById(id)
    R-->>C: Ticket (RESOLVED, reopenCount 2)
    C->>L: transition(ticket, REOPENED, student1, REQUESTER, null)
    L->>L: ensureValidTransition ✓, ensureAuthorized ✓
    L->>L: ensureReopenLimitNotReached: reopenCount ≥ MAX_REOPEN_COUNT (2) ✗
    L--xC: ReopenLimitExceededException
    C--xH: exception propagates
    H-->>Owner: 409 Conflict {code: REOPEN_LIMIT_EXCEEDED}
    end

    Note over R,A: No save() and no append(): the ticket stays RESOLVED with reopenCount 2
```

---

## 3. Verification

| Diagram path | Automated test |
| :--- | :--- |
| §1 normal flow over HTTP | `TicketApiTest.fullLifecycleOverHttpEndsClosed` |
| §1 audit entries | `TicketAuditTrailTest.scenario1FullLifecycleRecordsOneEntryPerTransitionInOrder` |
| §2 (a) non-owner reopen | `TicketReopenLimitTest.nonOwnerRequesterCannotReopenAndCountIsUnchanged` |
| §2 (b) reopen limit over HTTP | `TicketApiTest.thirdReopenReturns409ReopenLimitExceeded` |
| §2 no audit entry on rejection | `TicketAuditTrailTest.rejectedTransitionsWriteNoAuditEntry`, `rejectedReopenBeyondLimitWritesNoAuditEntry` |
