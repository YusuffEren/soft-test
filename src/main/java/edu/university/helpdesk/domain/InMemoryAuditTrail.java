package edu.university.helpdesk.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class InMemoryAuditTrail implements AuditTrail {

    private final List<AuditEntry> entries = new ArrayList<>();

    @Override
    public synchronized void append(AuditEntry entry) {
        entries.add(Objects.requireNonNull(entry, "entry must not be null"));
    }

    @Override
    public synchronized List<AuditEntry> entriesFor(UUID ticketId) {
        return entries.stream()
                .filter(entry -> entry.ticketId().equals(ticketId))
                .toList();
    }
}
