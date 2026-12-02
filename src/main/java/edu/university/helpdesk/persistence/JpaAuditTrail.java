package edu.university.helpdesk.persistence;

import edu.university.helpdesk.domain.AuditEntry;
import edu.university.helpdesk.domain.AuditTrail;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** JPA adapter for the {@link AuditTrail} port (SR-10): append-only, read back in insertion order. */
@Transactional
public class JpaAuditTrail implements AuditTrail {

    private final SpringDataAuditEntryRepository rows;

    public JpaAuditTrail(SpringDataAuditEntryRepository rows) {
        this.rows = rows;
    }

    @Override
    public void append(AuditEntry entry) {
        rows.save(AuditEntryEntity.from(Objects.requireNonNull(entry, "entry must not be null")));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditEntry> entriesFor(UUID ticketId) {
        return rows.findByTicketIdOrderByIdAsc(ticketId).stream().map(AuditEntryEntity::toDomain).toList();
    }
}
