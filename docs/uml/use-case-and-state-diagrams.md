# UML Use Case and State Diagrams (`IT-11`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Yusuf  
**Linked Requirements:** `UR-01..UR-06`, `SR-01..SR-12`

---

## 1. Use Case Diagram (System Boundary & Actors)

This diagram defines the MVP system boundary and the four stakeholder roles identified in `docs/01-proposal.md`. Notice that **Course Instructor / Lab Coordinator** is an indirectly affected stakeholder who escalates classroom outages through the IT Manager rather than operating the system directly.

```mermaid
flowchart LR
    Requester["Requester\n(Student / Staff)"]
    Tech["IT Support\nTechnician"]
    Manager["IT Support\nUnit Manager"]
    Instructor["Course Instructor /\nLab Coordinator\n(Indirect Stakeholder)"]

    subgraph Boundary["soft-test: University IT Help Desk System (MVP Boundary)"]
        UC1(["UC-1: Create & Classify Ticket\n(UR-01, SR-01..02)"])
        UC2(["UC-2: Assign Ticket to Technician\n(UR-02, SR-03)"])
        UC3(["UC-3: Start Work & Resolve Ticket\n(UR-03, SR-04..06)"])
        UC4(["UC-4: Reopen Resolved Ticket\n(UR-04, SR-07)"])
        UC5(["UC-5: Close Resolved Ticket\n(UR-03, SR-04..05)"])
        UC6(["UC-6: Evaluate SLA Deadline\n(UR-05, SR-08..09)"])
        UC7(["UC-7: View Service Dashboard\n(UR-06, SR-11)"])
    end

    Requester --> UC1
    Requester --> UC4
    Requester --> UC5

    Tech --> UC3

    Manager --> UC2
    Manager --> UC3
    Manager --> UC4
    Manager --> UC5
    Manager --> UC7

    UC1 -.->|includes| UC6
    UC7 -.->|includes| UC6
    Instructor -.->|escalates classroom outage| Manager
```

### Traceability & Architectural Notes
* **Out of Scope (Outside Boundary):** External email/SMS gateways, university SSO/LDAP, and automated machine diagnosis are excluded from the boundary and deferred.
* **Important Limitation:** The Use Case diagram shows *who* participates in each capability, not the detailed authorization matrix or guards; exact role and ownership policies are specified in `docs/04-specifications-and-decision-table.md` (`R1..R13`).

---

## 2. State Diagram — Ticket Lifecycle (`TicketStatus`)

A `Ticket` has a strict stateful lifecycle enforced by `TicketLifecycleService` (`SR-04`, `SR-05`, `SR-06`, `SR-07`). All transitions not shown below are rejected with `InvalidStateTransitionException` (HTTP `409 Conflict`).

```mermaid
stateDiagram-v2
    [*] --> OPEN : create() [valid fields]\nreopenCount = 0\nslaDeadline = createdAt + priority.slaDuration()

    OPEN --> ASSIGNED : assign(assigneeId)\n[role == MANAGER]

    ASSIGNED --> IN_PROGRESS : transition(IN_PROGRESS)\n[assigned TECHNICIAN or MANAGER]

    IN_PROGRESS --> RESOLVED : transition(RESOLVED, note)\n[assigned TECHNICIAN or MANAGER\nAND note.trim().length >= 10]

    RESOLVED --> CLOSED : transition(CLOSED)\n[owner REQUESTER or MANAGER]

    RESOLVED --> REOPENED : transition(REOPENED)\n[owner REQUESTER or MANAGER\nAND reopenCount < 2]\n/ reopenCount++

    REOPENED --> IN_PROGRESS : transition(IN_PROGRESS)\n[assigned TECHNICIAN or MANAGER]

    CLOSED --> [*]
```

### How This Model Relates to Requirements & Evolution
* **Enforced Guards:**
  * `OPEN → ASSIGNED` requires `MANAGER` (`SR-03`).
  * `IN_PROGRESS → RESOLVED` requires a non-blank resolution note of at least 10 characters (`SR-06`).
  * `RESOLVED → REOPENED` requires `reopenCount < 2` (`SR-07`, `CONF-01`); a 3rd attempt throws `ReopenLimitExceededException` and leaves the ticket in `RESOLVED`.
  * `CLOSED` is a terminal state; no outgoing transitions are permitted (`SR-04`).
* **Planned Evolution (Week 3–4 Change Challenge):** When the Priority-Based Escalation Policy is introduced in Week 3, overdue `HIGH`/`CRITICAL` tickets in active states (`OPEN`, `ASSIGNED`, `IN_PROGRESS`, `REOPENED`) will carry an escalation flag/rule, and this diagram will be updated in v1.1 alongside `docs/change-log.md`.
