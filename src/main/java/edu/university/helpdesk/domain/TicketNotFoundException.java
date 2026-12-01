package edu.university.helpdesk.domain;

import java.util.UUID;

public class TicketNotFoundException extends RuntimeException {
    public TicketNotFoundException(UUID ticketId) {
        super("Ticket " + ticketId + " was not found");
    }
}
