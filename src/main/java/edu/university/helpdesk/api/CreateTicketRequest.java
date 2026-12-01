package edu.university.helpdesk.api;

import edu.university.helpdesk.domain.TicketCategory;
import edu.university.helpdesk.domain.TicketPriority;

public record CreateTicketRequest(
        String title,
        String description,
        TicketCategory category,
        TicketPriority priority,
        String requesterId
) {
}
