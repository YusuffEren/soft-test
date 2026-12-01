package edu.university.helpdesk.domain;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ServiceDashboardService {

    private final TicketRepository ticketRepository;
    private final SlaEvaluationService slaEvaluationService;

    public ServiceDashboardService(TicketRepository ticketRepository, SlaEvaluationService slaEvaluationService) {
        this.ticketRepository = Objects.requireNonNull(ticketRepository, "ticketRepository must not be null");
        this.slaEvaluationService = Objects.requireNonNull(slaEvaluationService, "slaEvaluationService must not be null");
    }

    public DashboardSummary summarize(TicketStatus statusFilter, TicketPriority priorityFilter) {
        List<Ticket> tickets = ticketRepository.findAll().stream()
                .filter(t -> statusFilter == null || t.getStatus() == statusFilter)
                .filter(t -> priorityFilter == null || t.getPriority() == priorityFilter)
                .toList();

        Map<TicketStatus, Long> byStatus = new EnumMap<>(TicketStatus.class);
        for (TicketStatus status : TicketStatus.values()) {
            byStatus.put(status, 0L);
        }
        Map<TicketPriority, Long> byPriority = new EnumMap<>(TicketPriority.class);
        for (TicketPriority priority : TicketPriority.values()) {
            byPriority.put(priority, 0L);
        }
        long overdue = 0;
        for (Ticket ticket : tickets) {
            byStatus.put(ticket.getStatus(), byStatus.get(ticket.getStatus()) + 1);
            byPriority.put(ticket.getPriority(), byPriority.get(ticket.getPriority()) + 1);
            if (slaEvaluationService.evaluate(ticket).overdue()) {
                overdue++;
            }
        }
        return new DashboardSummary(tickets.size(), byStatus, byPriority, overdue);
    }
}
