package edu.university.helpdesk.domain;

public enum TicketStatus {
    OPEN,
    ASSIGNED,
    IN_PROGRESS,
    RESOLVED,
    REOPENED,
    CLOSED;

    public boolean isSlaStopped() {
        return this == RESOLVED || this == CLOSED;
    }
}
