package edu.university.helpdesk.domain;

import java.time.Instant;
import java.util.UUID;

public class Ticket {
    private final UUID id;
    private final String title;
    private final String description;
    private final TicketCategory category;
    private final TicketPriority priority;
    private final String requesterId;
    private String assigneeId;
    private TicketStatus status;
    private int reopenCount;
    private final Instant createdAt;
    private final Instant slaDeadline;
    private String resolutionNote;
    private Instant resolvedAt;

    public Ticket(
            UUID id,
            String title,
            String description,
            TicketCategory category,
            TicketPriority priority,
            String requesterId,
            TicketStatus status,
            int reopenCount,
            Instant createdAt,
            Instant slaDeadline
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.requesterId = requesterId;
        this.status = status;
        this.reopenCount = reopenCount;
        this.createdAt = createdAt;
        this.slaDeadline = slaDeadline;
    }

    /**
     * Rebuilds a ticket from stored state (persistence adapters only). Unlike the creation path through
     * {@link TicketFactory}, it also restores the fields that lifecycle transitions set later.
     */
    public static Ticket rehydrate(
            UUID id,
            String title,
            String description,
            TicketCategory category,
            TicketPriority priority,
            String requesterId,
            String assigneeId,
            TicketStatus status,
            int reopenCount,
            Instant createdAt,
            Instant slaDeadline,
            String resolutionNote,
            Instant resolvedAt
    ) {
        Ticket ticket = new Ticket(
                id, title, description, category, priority, requesterId, status, reopenCount, createdAt, slaDeadline
        );
        ticket.assigneeId = assigneeId;
        ticket.resolutionNote = resolutionNote;
        ticket.resolvedAt = resolvedAt;
        return ticket;
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TicketCategory getCategory() {
        return category;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public String getRequesterId() {
        return requesterId;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public int getReopenCount() {
        return reopenCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSlaDeadline() {
        return slaDeadline;
    }

    public String getAssigneeId() {
        return assigneeId;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    void assignTo(String assigneeId) {
        this.assigneeId = assigneeId;
        this.status = TicketStatus.ASSIGNED;
    }

    void markResolved(String resolutionNote, Instant resolvedAt) {
        this.resolutionNote = resolutionNote;
        this.resolvedAt = resolvedAt;
        this.status = TicketStatus.RESOLVED;
    }

    void markReopened() {
        this.reopenCount++;
        this.status = TicketStatus.REOPENED;
    }

    void updateStatus(TicketStatus newStatus) {
        this.status = newStatus;
    }
}
