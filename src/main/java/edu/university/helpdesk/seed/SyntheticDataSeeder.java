package edu.university.helpdesk.seed;

import edu.university.helpdesk.domain.Ticket;
import edu.university.helpdesk.domain.TicketCategory;
import edu.university.helpdesk.domain.TicketFactory;
import edu.university.helpdesk.domain.TicketLifecycleService;
import edu.university.helpdesk.domain.TicketPriority;
import edu.university.helpdesk.domain.TicketRepository;
import edu.university.helpdesk.domain.TicketStatus;
import edu.university.helpdesk.domain.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;

/**
 * Loads synthetic tickets for the Docker Compose test deployment (profile {@code seed}). Tickets are created and
 * moved through the real domain services, so every seeded state also has a consistent audit trail (SR-10).
 * Only synthetic users ({@code student1..5}, {@code tech1..3}, {@code mgr1}) and no personal data are used.
 * The seeder does nothing when tickets already exist, so restarting the stack never duplicates data.
 */
@Component
@Profile("seed")
public class SyntheticDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SyntheticDataSeeder.class);

    private static final String[][] SAMPLES = {
            {"Projector HDMI port dead in B-204", "Projector in room B-204 shows no signal from the lectern PC"},
            {"Lab PC fails to boot", "PC #12 in Lab C shows a blue screen on startup"},
            {"Campus Wi-Fi drops in library", "Eduroam disconnects every few minutes on the library second floor"},
            {"Cannot access course portal", "Login to the course portal fails with an access denied message"},
            {"Printer jam in admin office", "Shared printer in room A-110 jams on every double-sided job"},
            {"Statistics software licence expired", "The statistics package in Lab D reports an expired licence"},
    };
    private static final TicketStatus[] TARGET_STATES = {
            TicketStatus.OPEN, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS,
            TicketStatus.RESOLVED, TicketStatus.CLOSED, TicketStatus.REOPENED,
    };

    private final Clock clock;
    private final TicketLifecycleService lifecycleService;
    private final TicketRepository ticketRepository;
    private final TransactionTemplate transactionTemplate;
    private final int ticketCount;

    public SyntheticDataSeeder(
            Clock clock,
            TicketLifecycleService lifecycleService,
            TicketRepository ticketRepository,
            TransactionTemplate transactionTemplate,
            @Value("${helpdesk.seed.ticket-count:30}") int ticketCount
    ) {
        this.clock = clock;
        this.lifecycleService = lifecycleService;
        this.ticketRepository = ticketRepository;
        this.transactionTemplate = transactionTemplate;
        this.ticketCount = ticketCount;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!ticketRepository.findAll().isEmpty()) {
            log.info("Seed skipped: tickets already exist");
            return;
        }
        transactionTemplate.executeWithoutResult(status -> {
            for (int i = 0; i < ticketCount; i++) {
                ticketRepository.save(seedTicket(i));
            }
        });
        log.info("Seeded {} synthetic tickets", ticketCount);
    }

    private Ticket seedTicket(int i) {
        // Spread creation times over the last 4 days so the dashboard shows a mix of on-time, overdue and escalated tickets.
        Clock createdClock = Clock.offset(clock, Duration.ofHours(-((i * 7L) % 96)));
        String[] sample = SAMPLES[i % SAMPLES.length];
        Ticket ticket = new TicketFactory(createdClock).create(
                sample[0],
                sample[1],
                TicketCategory.values()[i % TicketCategory.values().length],
                TicketPriority.values()[i % TicketPriority.values().length],
                "student" + (i % 5 + 1)
        );
        advance(ticket, TARGET_STATES[i % TARGET_STATES.length], "tech" + (i % 3 + 1));
        return ticket;
    }

    private void advance(Ticket ticket, TicketStatus target, String technician) {
        if (target == TicketStatus.OPEN) {
            return;
        }
        lifecycleService.assign(ticket, "mgr1", UserRole.MANAGER, technician);
        if (target == TicketStatus.ASSIGNED) {
            return;
        }
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, technician, UserRole.TECHNICIAN);
        if (target == TicketStatus.IN_PROGRESS) {
            return;
        }
        lifecycleService.transition(ticket, TicketStatus.RESOLVED, technician, UserRole.TECHNICIAN,
                "Synthetic seed: issue fixed and verified on site");
        if (target == TicketStatus.CLOSED) {
            lifecycleService.transition(ticket, TicketStatus.CLOSED, ticket.getRequesterId(), UserRole.REQUESTER);
        } else if (target == TicketStatus.REOPENED) {
            lifecycleService.transition(ticket, TicketStatus.REOPENED, ticket.getRequesterId(), UserRole.REQUESTER,
                    "Synthetic seed: problem came back");
        }
    }
}
