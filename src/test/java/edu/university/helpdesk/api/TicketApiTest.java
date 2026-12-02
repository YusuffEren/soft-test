package edu.university.helpdesk.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IT-17 — REST endpoints and exception → HTTP mapping (Form-Based Spec #1, OI-04, OI-05).
 * Controller + domain services + JPA persistence adapters (embedded H2), wired by Spring.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TicketApiTest {

    private static final String VALID_TICKET = """
            {"title":"Lab PC fails to boot","description":"PC #12 in Lab C shows blue screen on startup",
             "category":"HARDWARE","priority":"MEDIUM","requesterId":"student1"}
            """;

    @Autowired
    private MockMvc mockMvc;

    private String createTicket() throws Exception {
        String body = mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(VALID_TICKET))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions changeStatus(String id, String target, String actorId, String role, String extra) throws Exception {
        String json = "{\"targetStatus\":\"" + target + "\",\"actorId\":\"" + actorId + "\",\"actorRole\":\"" + role + "\""
                + (extra == null ? "" : "," + extra) + "}";
        return mockMvc.perform(patch("/api/tickets/" + id + "/status").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String createResolvedTicket() throws Exception {
        String id = createTicket();
        changeStatus(id, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"").andExpect(status().isOk());
        resolve(id);
        return id;
    }

    private void resolve(String id) throws Exception {
        changeStatus(id, "IN_PROGRESS", "tech1", "TECHNICIAN", null).andExpect(status().isOk());
        changeStatus(id, "RESOLVED", "tech1", "TECHNICIAN", "\"note\":\"Reimaged disk and verified clean boot\"")
                .andExpect(status().isOk());
    }

    @Test
    void createReturns201WithLocationAndInitialState() throws Exception {
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(VALID_TICKET))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/tickets/")))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.reopenCount").value(0))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.slaDeadline").exists());
    }

    @Test
    void createWithTwoCharacterTitleReturns400() throws Exception {
        // AC-10.2
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TICKET.replace("Lab PC fails to boot", "PC")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("title")));
    }

    @Test
    void createWithUnknownPriorityReturns400() throws Exception {
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TICKET.replace("MEDIUM", "URGENT")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void getReturnsCreatedTicket() throws Exception {
        String id = createTicket();

        mockMvc.perform(get("/api/tickets/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.requesterId").value("student1"));
    }

    @Test
    void unknownTicketReturns404() throws Exception {
        mockMvc.perform(get("/api/tickets/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
    }

    @Test
    void fullLifecycleOverHttpEndsClosed() throws Exception {
        String id = createResolvedTicket();

        changeStatus(id, "CLOSED", "student1", "REQUESTER", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.assigneeId").value("tech1"))
                .andExpect(jsonPath("$.resolutionNote").value("Reimaged disk and verified clean boot"));
    }

    @Test
    void invalidJumpReturns409AndKeepsState() throws Exception {
        // AC-13.1
        String id = createTicket();

        changeStatus(id, "RESOLVED", "mgr1", "MANAGER", "\"note\":\"Closing without any work\"")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE_TRANSITION"));
        mockMvc.perform(get("/api/tickets/" + id)).andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void shortResolutionNoteReturns400AndKeepsInProgress() throws Exception {
        // AC-13.2
        String id = createTicket();
        changeStatus(id, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"");
        changeStatus(id, "IN_PROGRESS", "tech1", "TECHNICIAN", null);

        changeStatus(id, "RESOLVED", "tech1", "TECHNICIAN", "\"note\":\"fixed\"")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RESOLUTION_NOTE_REQUIRED"));
        mockMvc.perform(get("/api/tickets/" + id)).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void otherTechnicianReturns403AndKeepsAssigned() throws Exception {
        // AC-13.3
        String id = createTicket();
        changeStatus(id, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"");

        changeStatus(id, "IN_PROGRESS", "tech2", "TECHNICIAN", null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED_TRANSITION"));
        mockMvc.perform(get("/api/tickets/" + id)).andExpect(jsonPath("$.status").value("ASSIGNED"));
    }

    @Test
    void thirdReopenReturns409ReopenLimitExceeded() throws Exception {
        // AC-16.1, AC-16.2
        String id = createResolvedTicket();
        changeStatus(id, "REOPENED", "student1", "REQUESTER", null).andExpect(jsonPath("$.reopenCount").value(1));
        resolve(id);
        changeStatus(id, "REOPENED", "student1", "REQUESTER", null).andExpect(jsonPath("$.reopenCount").value(2));
        resolve(id);

        changeStatus(id, "REOPENED", "student1", "REQUESTER", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REOPEN_LIMIT_EXCEEDED"));
        mockMvc.perform(get("/api/tickets/" + id))
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.reopenCount").value(2));
    }

    @Test
    void blankActorIdReturns400() throws Exception {
        // OI-05
        String id = createTicket();

        changeStatus(id, "ASSIGNED", " ", "MANAGER", "\"assigneeId\":\"tech1\"")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/tickets/" + id)).andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void tooLongResolutionNoteReturns400NotServerErrorAndKeepsInProgress() throws Exception {
        // PR #10 review finding: a 1001-character note used to fail at commit (VARCHAR(1000)) with a 500.
        String id = createTicket();
        changeStatus(id, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"");
        changeStatus(id, "IN_PROGRESS", "tech1", "TECHNICIAN", null);

        changeStatus(id, "RESOLVED", "tech1", "TECHNICIAN", "\"note\":\"" + "x".repeat(1001) + "\"")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/tickets/" + id)).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void tooLongActorIdReturns400() throws Exception {
        String id = createTicket();

        changeStatus(id, "ASSIGNED", "m".repeat(256), "MANAGER", "\"assigneeId\":\"tech1\"")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/tickets/" + id)).andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void createdAtFromPostEqualsValueReadBackFromDatabase() throws Exception {
        String created = mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(VALID_TICKET))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.id");
        String fetched = mockMvc.perform(get("/api/tickets/" + id)).andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat((String) JsonPath.read(fetched, "$.createdAt"))
                .isEqualTo(JsonPath.read(created, "$.createdAt"));
        org.assertj.core.api.Assertions.assertThat((String) JsonPath.read(fetched, "$.slaDeadline"))
                .isEqualTo(JsonPath.read(created, "$.slaDeadline"));
    }
}
