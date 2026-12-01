package edu.university.helpdesk.api;

import edu.university.helpdesk.domain.DashboardSummary;
import edu.university.helpdesk.domain.ServiceDashboardService;
import edu.university.helpdesk.domain.TicketPriority;
import edu.university.helpdesk.domain.TicketStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final ServiceDashboardService dashboardService;

    public DashboardController(ServiceDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardSummary summary(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority
    ) {
        return dashboardService.summarize(status, priority);
    }
}
