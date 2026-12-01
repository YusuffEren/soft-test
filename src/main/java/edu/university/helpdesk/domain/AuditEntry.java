package edu.university.helpdesk.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record AuditEntry(
        UUID ticketId,
        TicketStatus fromStatus,
        TicketStatus toStatus,
        String actorId,
        UserRole actorRole,
        Instant timestamp,
        String note
) {
    public AuditEntry {
        Objects.requireNonNull(ticketId, "ticketId must not be null");
        Objects.requireNonNull(fromStatus, "fromStatus must not be null");
        Objects.requireNonNull(toStatus, "toStatus must not be null");
        Objects.requireNonNull(actorRole, "actorRole must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
    }
}
