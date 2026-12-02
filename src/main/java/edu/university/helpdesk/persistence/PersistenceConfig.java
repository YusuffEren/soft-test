package edu.university.helpdesk.persistence;

import edu.university.helpdesk.domain.AuditTrail;
import edu.university.helpdesk.domain.TicketRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Plugs the JPA adapters into the domain ports (SR-10). Spring Boot supplies the datasource: embedded H2
 * by default, or PostgreSQL when {@code spring.datasource.url} points to it (Docker Compose, Week 4).
 */
@Configuration
public class PersistenceConfig {

    @Bean
    public TicketRepository ticketRepository(SpringDataTicketRepository rows) {
        return new JpaTicketRepository(rows);
    }

    @Bean
    public AuditTrail auditTrail(SpringDataAuditEntryRepository rows) {
        return new JpaAuditTrail(rows);
    }
}
