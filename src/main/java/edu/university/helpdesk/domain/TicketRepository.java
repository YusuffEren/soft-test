package edu.university.helpdesk.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port for tickets. The in-memory adapter is used until the JPA/PostgreSQL adapter lands (SR-10).
 */
public interface TicketRepository {

    Ticket save(Ticket ticket);

    Optional<Ticket> findById(UUID ticketId);

    List<Ticket> findAll();
}
