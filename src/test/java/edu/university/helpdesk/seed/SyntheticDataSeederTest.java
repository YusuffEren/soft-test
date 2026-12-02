package edu.university.helpdesk.seed;

import edu.university.helpdesk.domain.AuditTrail;
import edu.university.helpdesk.domain.Ticket;
import edu.university.helpdesk.domain.TicketRepository;
import edu.university.helpdesk.domain.TicketStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** IT-22 — Synthetic seed data for the Docker Compose deployment (profile {@code seed}). */
@SpringBootTest(properties = "helpdesk.seed.ticket-count=12")
@ActiveProfiles("seed")
class SyntheticDataSeederTest {

    @Autowired
    private TicketRepository tickets;

    @Autowired
    private AuditTrail auditTrail;

    @Autowired
    private SyntheticDataSeeder seeder;

    @Test
    void seedsRequestedCountAcrossAllStatusesWithConsistentAuditTrail() {
        List<Ticket> seeded = tickets.findAll();

        assertThat(seeded).hasSize(12);
        assertThat(seeded).extracting(Ticket::getStatus).contains(TicketStatus.values());
        assertThat(seeded).extracting(Ticket::getRequesterId).allMatch(id -> id.matches("student[1-5]"));
        for (Ticket ticket : seeded) {
            int expectedEntries = switch (ticket.getStatus()) {
                case OPEN -> 0;
                case ASSIGNED -> 1;
                case IN_PROGRESS -> 2;
                case RESOLVED -> 3;
                case CLOSED, REOPENED -> 4;
            };
            assertThat(auditTrail.entriesFor(ticket.getId())).hasSize(expectedEntries);
        }
    }

    @Test
    void runningTheSeederAgainDoesNotDuplicateTickets() {
        int before = tickets.findAll().size();

        seeder.run(new DefaultApplicationArguments());

        assertThat(tickets.findAll()).hasSize(before);
    }
}
