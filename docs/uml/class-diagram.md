# UML Core Domain Class Diagram (`IT-14`, updated in `IT-21`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Alper  
**Version:** 1.1 (matches `edu.university.helpdesk.domain` and `.persistence` after `CR-01` and `IT-21`)  
**Linked Requirements:** `SR-01..SR-11`, `SR-09` v1.1, `SR-11` v1.1, `NFR-02`, `NFR-03`

**Changes since v1.0:**
* `CR-01` escalation: `TicketPriority.isEscalated`, `SlaEvaluation.escalated`, `DashboardSummary.escalatedCount`.
* Dashboard service and the `TicketRepository` port (`IT-17`).
* `Ticket.rehydrate` and the JPA persistence adapters (`IT-21`, §2).

---

## 1. Domain Diagram

Only the core domain package (`edu.university.helpdesk.domain`) is shown. Spring Boot boilerplate (`HelpDeskApplication`, `HealthController`, REST DTOs) is excluded. Members are taken directly from the source code. Visibility: `+` public, `-` private, `~` package-private.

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
        +rehydrate(id, title, description, category, priority, requesterId, assigneeId, status, reopenCount, createdAt, slaDeadline, resolutionNote, resolvedAt)$ Ticket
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
        +boolean escalated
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

    class TicketRepository {
        <<interface>>
        +save(Ticket ticket) Ticket
        +findById(UUID ticketId) Optional~Ticket~
        +findAll() List~Ticket~
    }

    class InMemoryTicketRepository {
        -Map tickets
    }

    class ServiceDashboardService {
        -TicketRepository ticketRepository
        -SlaEvaluationService slaEvaluationService
        +summarize(statusFilter, priorityFilter) DashboardSummary
    }

    class DashboardSummary {
        <<record>>
        +long totalTickets
        +Map countByStatus
        +Map countByPriority
        +long overdueCount
        +long escalatedCount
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
        -Duration slaDuration
        -Duration escalationGracePeriod
        +slaDuration() Duration
        +isEscalated(Instant now, Instant slaDeadline) boolean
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
    class ResolutionNoteRequiredException
    class TicketNotFoundException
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
    TicketLifecycleService ..> ResolutionNoteRequiredException : throws

    AuditTrail <|.. InMemoryAuditTrail
    InMemoryAuditTrail o-- "0..*" AuditEntry
    AuditEntry --> TicketStatus
    AuditEntry --> UserRole

    SlaEvaluationService ..> Ticket : reads
    SlaEvaluationService ..> SlaEvaluation : returns
    SlaEvaluationService ..> TicketPriority : isEscalated

    TicketRepository <|.. InMemoryTicketRepository
    InMemoryTicketRepository o-- "0..*" Ticket
    ServiceDashboardService --> "1" TicketRepository
    ServiceDashboardService --> "1" SlaEvaluationService
    ServiceDashboardService ..> DashboardSummary : returns

    RuntimeException <|-- TicketValidationException
    TicketValidationException <|-- ResolutionNoteRequiredException
    RuntimeException <|-- InvalidStateTransitionException
    RuntimeException <|-- UnauthorizedTransitionException
    RuntimeException <|-- ReopenLimitExceededException
    RuntimeException <|-- TicketNotFoundException
```

---

## 2. Persistence Adapters (`edu.university.helpdesk.persistence`, `IT-21`)

The domain stays free of JPA annotations. Adapters implement the two domain ports and map between domain objects and JPA rows.

```mermaid
classDiagram
    direction LR

    class TicketRepository {
        <<interface>>
    }
    class AuditTrail {
        <<interface>>
    }

    class JpaTicketRepository {
        -SpringDataTicketRepository rows
        +save(Ticket ticket) Ticket
        +findById(UUID ticketId) Optional~Ticket~
        +findAll() List~Ticket~
    }

    class JpaAuditTrail {
        -SpringDataAuditEntryRepository rows
        +append(AuditEntry entry)
        +entriesFor(UUID ticketId) List~AuditEntry~
    }

    class TicketEntity {
        <<entity>>
        -UUID id
        -TicketStatus status
        -String assigneeId
        -int reopenCount
        -String resolutionNote
        -Instant resolvedAt
        -long version
        ~from(Ticket ticket)$ TicketEntity
        ~copyMutableStateFrom(Ticket ticket)
        ~toDomain() Ticket
    }

    class AuditEntryEntity {
        <<entity>>
        -Long id
        -UUID ticketId
        -TicketStatus fromStatus
        -TicketStatus toStatus
        -String actorId
        -UserRole actorRole
        -Instant occurredAt
        -String note
        ~from(AuditEntry entry)$ AuditEntryEntity
        ~toDomain() AuditEntry
    }

    class SpringDataTicketRepository {
        <<interface>>
    }
    class SpringDataAuditEntryRepository {
        <<interface>>
        +findByTicketIdOrderByIdAsc(UUID ticketId) List
        +countByTicketId(UUID ticketId) long
    }

    TicketRepository <|.. JpaTicketRepository
    AuditTrail <|.. JpaAuditTrail
    JpaTicketRepository --> "1" SpringDataTicketRepository
    JpaAuditTrail --> "1" SpringDataAuditEntryRepository
    SpringDataTicketRepository ..> TicketEntity : stores
    SpringDataAuditEntryRepository ..> AuditEntryEntity : stores
```

`TicketEntity` keeps only the mutable fields in the diagram; it also stores the immutable creation fields (`title`, `description`, `category`, `priority`, `requesterId`, `createdAt`, `slaDeadline`). `PersistenceConfig` registers the two JPA adapters as the Spring beans for the ports. The in-memory adapters are used only by unit tests.

---

## 3. Design Notes & Traceability

| Class / Element | Responsibility | Requirements |
| :--- | :--- | :--- |
| `TicketFactory` | Validates input and creates an `OPEN` ticket with `reopenCount = 0` and `slaDeadline = createdAt + priority.slaDuration()` | `SR-01`, `SR-02`, `SR-08` |
| `Ticket` | Aggregate holding ticket state. Mutators are package-private, so only domain services in the same package can change state | `SR-01`, `SR-03..SR-07` |
| `TicketLifecycleService` | State machine (`ALLOWED_TRANSITIONS`), role/ownership checks, resolution-note and reopen-limit guards, audit recording | `SR-03..SR-07`, `SR-10`, `NFR-03` |
| `SlaEvaluationService` / `SlaEvaluation` | Deterministic overdue and escalation evaluation using the injected UTC `Clock` | `SR-08`, `SR-09` v1.1, `NFR-02` |
| `TicketPriority.isEscalated` | Priority-specific escalation grace period: `CRITICAL` 0, `HIGH` 60 min, `MEDIUM`/`LOW` none (`CR-01`) | `SR-09` v1.1 |
| `ServiceDashboardService` / `DashboardSummary` | Counts by status and priority, plus overdue and escalated totals, with optional filters | `SR-11` v1.1 |
| `AuditTrail` / `AuditEntry` | Append-only transition history behind a port | `SR-10` |
| `TicketRepository` / `AuditTrail` ports + JPA adapters | The domain depends only on the ports. `JpaTicketRepository` and `JpaAuditTrail` store rows on H2/PostgreSQL. `TicketEntity.version` provides optimistic locking | `SR-10`, `R-07` |
| Exceptions | Map 1:1 to the error codes in Form-Based Spec #1. `ApiExceptionHandler` translates them to `400`/`403`/`404`/`409`, and a stale write to `409 CONCURRENT_UPDATE` | `SR-02`, `SR-04..SR-07` |

* **Injected `Clock`:** `TicketFactory`, `TicketLifecycleService` and `SlaEvaluationService` all take a `java.time.Clock`, so every time-dependent rule is testable without sleeps (`NFR-02`).
* **Why `Ticket` has no public setters:** state can only change through `TicketLifecycleService`. Every change therefore passes the guards in the Decision Table (`R1..R13`) and produces an audit entry.
* **Why `Ticket.rehydrate` is public:** the persistence adapters live in another package and must rebuild lifecycle fields (`assigneeId`, `resolutionNote`, `resolvedAt`). It sets state but does not bypass the guards: every *change* still goes through `TicketLifecycleService`.
* **Not modelled here:** REST controllers and DTOs (see the [Sequence Diagrams](sequence-diagrams.md)) and Spring configuration classes.
