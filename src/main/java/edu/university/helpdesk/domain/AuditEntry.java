package edu.university.helpdesk.domain;

import java.time.Instant;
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
}
