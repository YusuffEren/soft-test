package edu.university.helpdesk.api;

import edu.university.helpdesk.domain.SlaEvaluation;
import edu.university.helpdesk.domain.Ticket;
import edu.university.helpdesk.domain.TicketCategory;
import edu.university.helpdesk.domain.TicketPriority;
import edu.university.helpdesk.domain.TicketStatus;

import java.time.Instant;
import java.util.UUID;

public record TicketResponse(
        UUID id,
        String title,
        String description,
        TicketCategory category,
        TicketPriority priority,
        TicketStatus status,
        String requesterId,
        String assigneeId,
        int reopenCount,
        Instant createdAt,
        Instant slaDeadline,
        boolean overdue,
        boolean escalated,
        String resolutionNote,
        Instant resolvedAt
) {
    static TicketResponse from(Ticket ticket, SlaEvaluation sla) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getRequesterId(),
                ticket.getAssigneeId(),
                ticket.getReopenCount(),
                ticket.getCreatedAt(),
                ticket.getSlaDeadline(),
                sla.overdue(),
                sla.escalated(),
                ticket.getResolutionNote(),
                ticket.getResolvedAt()
        );
    }
}
