package edu.university.helpdesk.domain;

import java.util.List;
import java.util.UUID;

public interface AuditTrail {

    void append(AuditEntry entry);

    List<AuditEntry> entriesFor(UUID ticketId);
}
