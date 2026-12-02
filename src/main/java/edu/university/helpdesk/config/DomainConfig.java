package edu.university.helpdesk.config;

import edu.university.helpdesk.domain.AuditTrail;
import edu.university.helpdesk.domain.ServiceDashboardService;
import edu.university.helpdesk.domain.SlaEvaluationService;
import edu.university.helpdesk.domain.TicketFactory;
import edu.university.helpdesk.domain.TicketLifecycleService;
import edu.university.helpdesk.domain.TicketRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Wires the framework-free domain services into Spring. The persistence ports (TicketRepository,
 * AuditTrail) are provided by the JPA adapters in {@code edu.university.helpdesk.persistence} (SR-10).
 */
@Configuration
public class DomainConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public TicketFactory ticketFactory(Clock clock) {
        return new TicketFactory(clock);
    }

    @Bean
    public TicketLifecycleService ticketLifecycleService(Clock clock, AuditTrail auditTrail) {
        return new TicketLifecycleService(clock, auditTrail);
    }

    @Bean
    public SlaEvaluationService slaEvaluationService(Clock clock) {
        return new SlaEvaluationService(clock);
    }

    @Bean
    public ServiceDashboardService serviceDashboardService(
            TicketRepository ticketRepository,
            SlaEvaluationService slaEvaluationService
    ) {
        return new ServiceDashboardService(ticketRepository, slaEvaluationService);
    }
}
