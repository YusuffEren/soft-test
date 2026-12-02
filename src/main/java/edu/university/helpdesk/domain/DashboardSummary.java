package edu.university.helpdesk.domain;

import java.util.Map;

/**
 * SR-11 v1.1 service dashboard: counts grouped by status and priority plus currently overdue and escalated tickets.
 */
public record DashboardSummary(
        long totalTickets,
        Map<TicketStatus, Long> countByStatus,
        Map<TicketPriority, Long> countByPriority,
        long overdueCount,
        long escalatedCount
) {
}
