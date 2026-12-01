package edu.university.helpdesk.domain;

public class ServiceDashboardService {

    public ServiceDashboardService(TicketRepository ticketRepository, SlaEvaluationService slaEvaluationService) {
    }

    public DashboardSummary summarize(TicketStatus statusFilter, TicketPriority priorityFilter) {
        throw new UnsupportedOperationException("Service dashboard not yet implemented");
    }
}
