package edu.university.helpdesk.persistence;

import edu.university.helpdesk.domain.AuditEntry;
import edu.university.helpdesk.domain.TicketStatus;
import edu.university.helpdesk.domain.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Append-only JPA row for an {@link AuditEntry} (SR-10). The generated id keeps insertion order. */
@Entity
@Table(name = "ticket_audit_entries", indexes = @Index(name = "ix_audit_ticket", columnList = "ticket_id"))
public class AuditEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_id", nullable = false)
    private UUID ticketId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", nullable = false, length = 16)
    private TicketStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 16)
    private TicketStatus toStatus;

    @Column(name = "actor_id")
    private String actorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_role", nullable = false, length = 16)
    private UserRole actorRole;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(length = 1000)
    private String note;

    protected AuditEntryEntity() {
        // for JPA
    }

    static AuditEntryEntity from(AuditEntry entry) {
        AuditEntryEntity entity = new AuditEntryEntity();
        entity.ticketId = entry.ticketId();
        entity.fromStatus = entry.fromStatus();
        entity.toStatus = entry.toStatus();
        entity.actorId = entry.actorId();
        entity.actorRole = entry.actorRole();
        entity.occurredAt = entry.timestamp();
        entity.note = entry.note();
        return entity;
    }

    AuditEntry toDomain() {
        return new AuditEntry(ticketId, fromStatus, toStatus, actorId, actorRole, occurredAt, note);
    }

    public Long getId() {
        return id;
    }

    public UUID getTicketId() {
        return ticketId;
    }

    public TicketStatus getFromStatus() {
        return fromStatus;
    }

    public TicketStatus getToStatus() {
        return toStatus;
    }

    public String getActorId() {
        return actorId;
    }

    public UserRole getActorRole() {
        return actorRole;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getNote() {
        return note;
    }
}
