# UML Core Domain Class Diagram (`IT-14`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Alper  
**Version:** 1.0 (matches `edu.university.helpdesk.domain` after TDD #5, commit `26662de`)  
**Linked Requirements:** `SR-01..SR-10`, `NFR-02`, `NFR-03`

---

## 1. Diagram

Only the core domain package (`edu.university.helpdesk.domain`) is shown. Spring Boot boilerplate (`HelpDeskApplication`, `HealthController`) is excluded. Members are taken directly from the source code. Visibility: `+` public, `-` private, `~` package-private.

```mermaid
classDiagram
    direction LR

    class Ticket {
        -UUID id
        -String title
        -String description
        -TicketCategory category
        -TicketPriority priority
        -String requesterId
        -String assigneeId
        -TicketStatus status
        -int reopenCount
        -Instant createdAt
        -Instant slaDeadline
        -String resolutionNote
        -Instant resolvedAt
        +getId() UUID
        +getStatus() TicketStatus
        +getReopenCount() int
        +getSlaDeadline() Instant
        +getAssigneeId() String
        +getRequesterId() String
        ~assignTo(String assigneeId)
        ~markResolved(String note, Instant resolvedAt)
        ~markReopened()
        ~updateStatus(TicketStatus newStatus)
    }

    class TicketFactory {
        +int MIN_TITLE_LENGTH$
        +int MAX_TITLE_LENGTH$
        +int MIN_DESCRIPTION_LENGTH$
        +int MAX_DESCRIPTION_LENGTH$
        -Clock clock
        +create(title, description, category, priority, requesterId) Ticket
    }

    class TicketLifecycleService {
        +int MIN_RESOLUTION_NOTE_LENGTH$
        +int MAX_REOPEN_COUNT$
        -Map ALLOWED_TRANSITIONS$
        -Clock clock
        -AuditTrail auditTrail
        +assign(ticket, actorId, actorRole, assigneeId) Ticket
        +transition(ticket, targetStatus, actorId, actorRole, note) Ticket
        -ensureValidTransition(from, to)
        -ensureAuthorized(ticket, to, actorId, actorRole)
        -ensureReopenLimitNotReached(ticket)
        -recordTransition(ticket, from, to, actorId, actorRole, at, note)
    }

    class SlaEvaluationService {
        -Clock clock
        +evaluate(Ticket ticket) SlaEvaluation
    }

    class SlaEvaluation {
        <<record>>
        +Instant slaDeadline
        +boolean overdue
        +long remainingOrOverdueMinutes
        +stopped(Instant deadline)$ SlaEvaluation
    }

    class AuditEntry {
        <<record>>
        +UUID ticketId
        +TicketStatus fromStatus
        +TicketStatus toStatus
        +String actorId
        +UserRole actorRole
        +Instant timestamp
        +String note
    }

    class AuditTrail {
        <<interface>>
        +append(AuditEntry entry)
        +entriesFor(UUID ticketId) List~AuditEntry~
    }

    class InMemoryAuditTrail {
        -List~AuditEntry~ entries
    }

    class TicketStatus {
        <<enumeration>>
        OPEN
        ASSIGNED
        IN_PROGRESS
        RESOLVED
        REOPENED
        CLOSED
        +isSlaStopped() boolean
    }

    class TicketPriority {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
        CRITICAL
        +slaDuration() Duration
    }

    class TicketCategory {
        <<enumeration>>
        HARDWARE
        SOFTWARE
        NETWORK
        ACCESS
    }

    class UserRole {
        <<enumeration>>
        REQUESTER
        TECHNICIAN
        MANAGER
    }

    class TicketValidationException
    class InvalidStateTransitionException
    class UnauthorizedTransitionException
    class ReopenLimitExceededException
    class RuntimeException

    TicketFactory ..> Ticket : creates
    TicketFactory ..> TicketValidationException : throws
    Ticket --> "1" TicketStatus
    Ticket --> "1" TicketPriority
    Ticket --> "1" TicketCategory

    TicketLifecycleService ..> Ticket : mutates
    TicketLifecycleService --> "1" AuditTrail : records via
    TicketLifecycleService ..> AuditEntry : creates
    TicketLifecycleService ..> UserRole
    TicketLifecycleService ..> InvalidStateTransitionException : throws
    TicketLifecycleService ..> UnauthorizedTransitionException : throws
    TicketLifecycleService ..> ReopenLimitExceededException : throws
    TicketLifecycleService ..> TicketValidationException : throws

    AuditTrail <|.. InMemoryAuditTrail
    InMemoryAuditTrail o-- "0..*" AuditEntry
    AuditEntry --> TicketStatus
    AuditEntry --> UserRole

    SlaEvaluationService ..> Ticket : reads
    SlaEvaluationService ..> SlaEvaluation : returns

    RuntimeException <|-- TicketValidationException
    RuntimeException <|-- InvalidStateTransitionException
    RuntimeException <|-- UnauthorizedTransitionException
    RuntimeException <|-- ReopenLimitExceededException
```

---

## 2. Design Notes & Traceability

| Class / Element | Responsibility | Requirements |
| :--- | :--- | :--- |
| `TicketFactory` | Validates input and creates an `OPEN` ticket with `reopenCount = 0` and `slaDeadline = createdAt + priority.slaDuration()` | `SR-01`, `SR-02`, `SR-08` |
| `Ticket` | Aggregate holding ticket state. Mutators are package-private, so only domain services in the same package can change state | `SR-01`, `SR-03..SR-07` |
| `TicketLifecycleService` | State machine (`ALLOWED_TRANSITIONS`), role/ownership checks, resolution-note and reopen-limit guards, audit recording | `SR-03..SR-07`, `SR-10`, `NFR-03` |
| `SlaEvaluationService` / `SlaEvaluation` | Deterministic overdue evaluation using the injected UTC `Clock` | `SR-08`, `SR-09`, `NFR-02` |
| `AuditTrail` / `AuditEntry` / `InMemoryAuditTrail` | Append-only transition history. The interface is a port, so a JPA adapter can replace the in-memory one without changing the service | `SR-10` |
| Exceptions | Map 1:1 to the error codes in Form-Based Spec #1 (`400`, `403`, `409`). The REST layer will translate them to HTTP | `SR-02`, `SR-04..SR-07` |

* **Injected `Clock`:** `TicketFactory`, `TicketLifecycleService` and `SlaEvaluationService` all take a `java.time.Clock`, so every time-dependent rule is testable without sleeps (`NFR-02`).
* **Why `Ticket` has no public setters:** state can only change through `TicketLifecycleService`. Every change therefore passes the guards in the Decision Table (`R1..R13`) and produces an audit entry.
* **Not yet modelled (planned):** REST controllers and DTOs (`IT-17`, Buğra), the JPA persistence adapter for `Ticket` and `AuditTrail` (`SR-10` persistence half), the dashboard service (`SR-11`, TDD #6), and the Week 3 escalation policy change.
