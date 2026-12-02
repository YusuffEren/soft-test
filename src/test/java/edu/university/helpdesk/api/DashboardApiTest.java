package edu.university.helpdesk.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TDD Cycle #6 (IT-17) — {@code GET /api/dashboard} with optional status/priority filters (SR-11).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class DashboardApiTest {

    @Autowired
    private MockMvc mockMvc;

    private void createTicket(String priority) throws Exception {
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content("""
                {"title":"Projector HDMI port dead","description":"Classroom B-204 projector shows no signal",
                 "category":"HARDWARE","priority":"%s","requesterId":"student1"}
                """.formatted(priority))).andExpect(status().isCreated());
    }

    @Test
    void dashboardSummarizesStoredTickets() throws Exception {
        createTicket("HIGH");
        createTicket("HIGH");
        createTicket("LOW");

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets").value(3))
                .andExpect(jsonPath("$.countByStatus.OPEN").value(3))
                .andExpect(jsonPath("$.countByStatus.CLOSED").value(0))
                .andExpect(jsonPath("$.countByPriority.HIGH").value(2))
                .andExpect(jsonPath("$.countByPriority.LOW").value(1))
                .andExpect(jsonPath("$.overdueCount").value(0))
                .andExpect(jsonPath("$.escalatedCount").value(0));
    }

    @Test
    void dashboardAppliesPriorityFilter() throws Exception {
        createTicket("HIGH");
        createTicket("LOW");

        mockMvc.perform(get("/api/dashboard").param("priority", "LOW"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets").value(1))
                .andExpect(jsonPath("$.countByPriority.HIGH").value(0));
    }

    @Test
    void unknownFilterValueReturns400() throws Exception {
        mockMvc.perform(get("/api/dashboard").param("status", "DONE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
