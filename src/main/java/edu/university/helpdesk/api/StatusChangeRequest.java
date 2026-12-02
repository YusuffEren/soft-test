package edu.university.helpdesk.api;

import edu.university.helpdesk.domain.TicketStatus;
import edu.university.helpdesk.domain.UserRole;

/**
 * Body of {@code PATCH /api/tickets/{id}/status} (Form-Based Spec #1). Until authentication exists,
 * the actor context is passed explicitly as a synthetic user.
 */
public record StatusChangeRequest(
        TicketStatus targetStatus,
        String actorId,
        UserRole actorRole,
        String assigneeId,
        String note
) {
}
