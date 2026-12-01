package edu.university.helpdesk.domain;

import java.util.Map;

/**
 * SR-11 service dashboard: counts grouped by status and priority plus the number of currently overdue tickets.
 */
public record DashboardSummary(
        long totalTickets,
        Map<TicketStatus, Long> countByStatus,
        Map<TicketPriority, Long> countByPriority,
        long overdueCount
) {
}
