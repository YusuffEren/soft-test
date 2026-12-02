package edu.university.helpdesk.persistence;

import edu.university.helpdesk.domain.Ticket;
import edu.university.helpdesk.domain.TicketCategory;
import edu.university.helpdesk.domain.TicketPriority;
import edu.university.helpdesk.domain.TicketStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA row for a {@link Ticket} (SR-10). {@code @Version} gives optimistic locking, so two concurrent status
 * changes on the same ticket cannot both commit (R-07, Scenario 3).
 */
@Entity
@Table(name = "tickets")
public class TicketEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketPriority priority;

    @Column(name = "requester_id", nullable = false)
    private String requesterId;

    @Column(name = "assignee_id")
    private String assigneeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketStatus status;

    @Column(name = "reopen_count", nullable = false)
    private int reopenCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "sla_deadline", nullable = false)
    private Instant slaDeadline;

    @Column(name = "resolution_note", length = 1000)
    private String resolutionNote;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Version
    private long version;

    protected TicketEntity() {
        // for JPA
    }

    static TicketEntity from(Ticket ticket) {
        TicketEntity entity = new TicketEntity();
        entity.id = ticket.getId();
        entity.title = ticket.getTitle();
        entity.description = ticket.getDescription();
        entity.category = ticket.getCategory();
        entity.priority = ticket.getPriority();
        entity.requesterId = ticket.getRequesterId();
        entity.createdAt = ticket.getCreatedAt();
        entity.slaDeadline = ticket.getSlaDeadline();
        entity.copyMutableStateFrom(ticket);
        return entity;
    }

    /** Copies only the fields that lifecycle transitions can change; identity and creation data never change. */
    void copyMutableStateFrom(Ticket ticket) {
        this.assigneeId = ticket.getAssigneeId();
        this.status = ticket.getStatus();
        this.reopenCount = ticket.getReopenCount();
        this.resolutionNote = ticket.getResolutionNote();
        this.resolvedAt = ticket.getResolvedAt();
    }

    Ticket toDomain() {
        return Ticket.rehydrate(
                id, title, description, category, priority, requesterId, assigneeId,
                status, reopenCount, createdAt, slaDeadline, resolutionNote, resolvedAt
        );
    }

    public UUID getId() {
        return id;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public String getAssigneeId() {
        return assigneeId;
    }

    public int getReopenCount() {
        return reopenCount;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public long getVersion() {
        return version;
    }
}
