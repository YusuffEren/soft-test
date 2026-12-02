package edu.university.helpdesk.persistence;

import edu.university.helpdesk.domain.Ticket;
import edu.university.helpdesk.domain.TicketRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA adapter for the {@link TicketRepository} port (SR-10). Inside one transaction, {@link #findById} and
 * {@link #save} work on the same managed row, so the {@code @Version} check catches a concurrent update.
 */
@Transactional
public class JpaTicketRepository implements TicketRepository {

    private final SpringDataTicketRepository rows;

    public JpaTicketRepository(SpringDataTicketRepository rows) {
        this.rows = rows;
    }

    @Override
    public Ticket save(Ticket ticket) {
        Objects.requireNonNull(ticket, "ticket must not be null");
        rows.findById(ticket.getId()).ifPresentOrElse(
                existing -> existing.copyMutableStateFrom(ticket),
                () -> rows.save(TicketEntity.from(ticket))
        );
        return ticket;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Ticket> findById(UUID ticketId) {
        return rows.findById(ticketId).map(TicketEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Ticket> findAll() {
        return rows.findAll().stream().map(TicketEntity::toDomain).toList();
    }
}
