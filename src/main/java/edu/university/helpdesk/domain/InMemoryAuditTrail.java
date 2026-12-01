package edu.university.helpdesk.domain;

import java.util.List;
import java.util.UUID;

public class InMemoryAuditTrail implements AuditTrail {

    @Override
    public void append(AuditEntry entry) {
        throw new UnsupportedOperationException("Audit trail not yet implemented");
    }

    @Override
    public List<AuditEntry> entriesFor(UUID ticketId) {
        throw new UnsupportedOperationException("Audit trail not yet implemented");
    }
}
