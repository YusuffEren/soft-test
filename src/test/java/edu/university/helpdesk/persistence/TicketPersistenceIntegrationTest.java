package edu.university.helpdesk.persistence;

import com.jayway.jsonpath.JsonPath;
import edu.university.helpdesk.domain.Ticket;
import edu.university.helpdesk.domain.TicketLifecycleService;
import edu.university.helpdesk.domain.TicketRepository;
import edu.university.helpdesk.domain.TicketStatus;
import edu.university.helpdesk.domain.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IT-21 — Persistence integration tests (SR-10, NFR-03, R-07): REST controller + domain services + JPA
 * adapters + embedded H2. Assertions read the database through the Spring Data repositories, not through
 * the domain adapters, so they check what was actually stored.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TicketPersistenceIntegrationTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-01T09:00:00Z");

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SpringDataTicketRepository ticketRows;

    @Autowired
    private SpringDataAuditEntryRepository auditRows;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TicketLifecycleService lifecycleService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private UUID createTicket() throws Exception {
        String body = mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Projector HDMI port dead in B-204",
                         "description":"Projector in room B-204 shows no signal from the lectern PC",
                         "category":"HARDWARE","priority":"HIGH","requesterId":"student1"}
                        """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(body, "$.id"));
    }

    private ResultActions changeStatus(UUID id, String target, String actorId, String role, String extra)
            throws Exception {
        String json = "{\"targetStatus\":\"" + target + "\",\"actorId\":\"" + actorId + "\",\"actorRole\":\""
                + role + "\"" + (extra == null ? "" : "," + extra) + "}";
        return mockMvc.perform(patch("/api/tickets/" + id + "/status")
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void scenario1LifecyclePersistsTicketStateAndOrderedAuditRows() throws Exception {
        UUID id = createTicket();
        changeStatus(id, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"").andExpect(status().isOk());
        changeStatus(id, "IN_PROGRESS", "tech1", "TECHNICIAN", null).andExpect(status().isOk());
        changeStatus(id, "RESOLVED", "tech1", "TECHNICIAN",
                "\"note\":\"Replaced damaged HDMI cable and verified signal\"").andExpect(status().isOk());
        changeStatus(id, "CLOSED", "student1", "REQUESTER", null).andExpect(status().isOk());

        TicketEntity row = ticketRows.findById(id).orElseThrow();
        assertThat(row.getStatus()).isEqualTo(TicketStatus.CLOSED);
        assertThat(row.getAssigneeId()).isEqualTo("tech1");
        assertThat(row.getResolutionNote()).isEqualTo("Replaced damaged HDMI cable and verified signal");
        assertThat(row.getResolvedAt()).isEqualTo(FIXED_NOW);
        assertThat(row.getVersion()).as("one insert plus four committed updates").isEqualTo(4);

        List<AuditEntryEntity> audit = auditRows.findByTicketIdOrderByIdAsc(id);
        assertThat(audit).extracting(AuditEntryEntity::getFromStatus).containsExactly(
                TicketStatus.OPEN, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED);
        assertThat(audit).extracting(AuditEntryEntity::getToStatus).containsExactly(
                TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.CLOSED);
        assertThat(audit).extracting(AuditEntryEntity::getActorId).containsExactly(
                "mgr1", "tech1", "tech1", "student1");
        assertThat(audit).extracting(AuditEntryEntity::getActorRole).containsExactly(
                UserRole.MANAGER, UserRole.TECHNICIAN, UserRole.TECHNICIAN, UserRole.REQUESTER);
        assertThat(audit).allSatisfy(entry -> assertThat(entry.getOccurredAt()).isEqualTo(FIXED_NOW));
        assertThat(audit.get(2).getNote()).isEqualTo("Replaced damaged HDMI cable and verified signal");
    }

    @Test
    void rejectedTransitionsLeaveTheDatabaseUnchanged() throws Exception {
        // NFR-03: rejected attempts cause 0 state mutations in persistence; Form-Based Spec #1: no state change.
        UUID id = createTicket();
        changeStatus(id, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"").andExpect(status().isOk());
        changeStatus(id, "IN_PROGRESS", "tech1", "TECHNICIAN", null).andExpect(status().isOk());
        long versionBefore = ticketRows.findById(id).orElseThrow().getVersion();
        long auditRowsBefore = auditRows.countByTicketId(id);

        changeStatus(id, "RESOLVED", "tech2", "TECHNICIAN", "\"note\":\"Replaced the HDMI cable\"")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED_TRANSITION"));
        changeStatus(id, "RESOLVED", "tech1", "TECHNICIAN", "\"note\":\"done\"")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RESOLUTION_NOTE_REQUIRED"));
        changeStatus(id, "CLOSED", "student1", "REQUESTER", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE_TRANSITION"));

        TicketEntity row = ticketRows.findById(id).orElseThrow();
        assertThat(row.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(row.getResolutionNote()).isNull();
        assertThat(row.getVersion()).isEqualTo(versionBefore);
        assertThat(auditRows.countByTicketId(id)).isEqualTo(auditRowsBefore);
    }

    @Test
    void concurrentUpdateOnTheSameTicketIsRejectedByTheVersionCheck() throws Exception {
        // R-07 / Scenario 3: two requests load the same ticket; the second commit must not overwrite the first.
        UUID id = createTicket();
        TransactionTemplate outer = new TransactionTemplate(transactionManager);
        TransactionTemplate inner = new TransactionTemplate(transactionManager);
        inner.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        assertThatThrownBy(() -> outer.executeWithoutResult(txStatus -> {
            Ticket stale = ticketRepository.findById(id).orElseThrow();

            inner.executeWithoutResult(innerStatus -> {
                Ticket fresh = ticketRepository.findById(id).orElseThrow();
                lifecycleService.assign(fresh, "mgr1", UserRole.MANAGER, "tech1");
                ticketRepository.save(fresh);
            });

            lifecycleService.assign(stale, "mgr2", UserRole.MANAGER, "tech2");
            ticketRepository.save(stale);
        })).isInstanceOf(OptimisticLockingFailureException.class);

        TicketEntity row = ticketRows.findById(id).orElseThrow();
        assertThat(row.getAssigneeId()).isEqualTo("tech1");
        assertThat(row.getVersion()).isEqualTo(1);
        assertThat(auditRows.findByTicketIdOrderByIdAsc(id))
                .as("the losing transaction's audit entry is rolled back with it")
                .extracting(AuditEntryEntity::getActorId).containsExactly("mgr1");
    }
}
