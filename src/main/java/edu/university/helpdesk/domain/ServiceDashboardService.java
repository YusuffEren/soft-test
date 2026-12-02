package edu.university.helpdesk.domain;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * SR-11 v1.1 service dashboard. Overdue and escalation use SR-09 v1.1 via {@link SlaEvaluationService},
 * so dashboard and ticket detail reads never disagree.
 */
public class ServiceDashboardService {

    private final TicketRepository ticketRepository;
    private final SlaEvaluationService slaEvaluationService;

    public ServiceDashboardService(TicketRepository ticketRepository, SlaEvaluationService slaEvaluationService) {
        this.ticketRepository = Objects.requireNonNull(ticketRepository, "ticketRepository must not be null");
        this.slaEvaluationService = Objects.requireNonNull(slaEvaluationService, "slaEvaluationService must not be null");
    }

    /**
     * @param statusFilter   only count tickets in this status, or {@code null} for all statuses
     * @param priorityFilter only count tickets with this priority, or {@code null} for all priorities
     */
    public DashboardSummary summarize(TicketStatus statusFilter, TicketPriority priorityFilter) {
        List<Ticket> tickets = ticketRepository.findAll().stream()
                .filter(matches(statusFilter, Ticket::getStatus))
                .filter(matches(priorityFilter, Ticket::getPriority))
                .toList();

        List<SlaEvaluation> evaluations = tickets.stream()
                .map(slaEvaluationService::evaluate)
                .toList();

        long overdueCount = evaluations.stream().filter(SlaEvaluation::overdue).count();
        long escalatedCount = evaluations.stream().filter(SlaEvaluation::escalated).count();

        return new DashboardSummary(
                tickets.size(),
                countBy(tickets, TicketStatus.class, Ticket::getStatus),
                countBy(tickets, TicketPriority.class, Ticket::getPriority),
                overdueCount,
                escalatedCount
        );
    }

    private static <E> Predicate<Ticket> matches(E filter, Function<Ticket, E> attribute) {
        return ticket -> filter == null || attribute.apply(ticket) == filter;
    }

    /** Counts per enum constant, with every constant present (zero when no ticket matches). */
    private static <E extends Enum<E>> Map<E, Long> countBy(
            List<Ticket> tickets,
            Class<E> type,
            Function<Ticket, E> attribute
    ) {
        Map<E, Long> counts = new EnumMap<>(type);
        for (E constant : type.getEnumConstants()) {
            counts.put(constant, 0L);
        }
        tickets.forEach(ticket -> counts.merge(attribute.apply(ticket), 1L, Long::sum));
        return Collections.unmodifiableMap(counts);
    }
}
