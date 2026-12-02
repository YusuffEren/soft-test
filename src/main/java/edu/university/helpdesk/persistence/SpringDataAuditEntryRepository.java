package edu.university.helpdesk.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataAuditEntryRepository extends JpaRepository<AuditEntryEntity, Long> {

    List<AuditEntryEntity> findByTicketIdOrderByIdAsc(UUID ticketId);

    long countByTicketId(UUID ticketId);
}
