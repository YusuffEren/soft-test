package edu.university.helpdesk.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port for tickets (SR-10). Implemented by {@code JpaTicketRepository} at runtime and by
 * {@link InMemoryTicketRepository} in unit tests.
 */
public interface TicketRepository {

    Ticket save(Ticket ticket);

    Optional<Ticket> findById(UUID ticketId);

    List<Ticket> findAll();
}
