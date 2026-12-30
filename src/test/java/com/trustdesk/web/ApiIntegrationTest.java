package com.trustdesk.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.api-token=test-token")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    private static final String TOKEN = "X-API-Token";
    @Autowired MockMvc mvc;

    @Test void rejectsMissingAndInvalidTokens() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.correlationId").isNotEmpty());
        mvc.perform(get("/api/tickets").header(TOKEN, "wrong")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/info")).andExpect(status().isUnauthorized());
    }

    @Test void servesUiAndHealthWithoutToken() throws Exception {
        for (String path : new String[]{"/index.html", "/app.js", "/styles.css", "/actuator/health", "/actuator/health/readiness"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test void returnsTicketContextWithSecurityAndCorrelationHeaders() throws Exception {
        mvc.perform(get("/api/tickets/TCK-100/context").header(TOKEN, "test-token").header("X-Correlation-Id", "abc-123"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", "abc-123"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(jsonPath("$.customer.verified").value(true))
                .andExpect(jsonPath("$.order.itemName").value("Wireless headphones"));
    }

    @Test void replacesUnsafeCorrelationId() throws Exception {
        mvc.perform(get("/actuator/health").header("X-Correlation-Id", "bad id!"))
                .andExpect(header().string("X-Correlation-Id", org.hamcrest.Matchers.not("bad id!")));
    }

    @Test void mapsErrorsToConsistentStatuses() throws Exception {
        mvc.perform(get("/api/tickets/TCK-404").header(TOKEN, "test-token"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("Ticket not found"));
        mvc.perform(post("/api/tickets/TCK-100/refund-review").header(TOKEN, "test-token"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isNotEmpty());
        mvc.perform(post("/api/tickets/TCK-100/refund-review").header(TOKEN, "test-token").header("Idempotency-Key", " "))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/tickets/TCK-200/refund-review").header(TOKEN, "test-token").header("Idempotency-Key", "k"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/unknown").header(TOKEN, "test-token")).andExpect(status().isNotFound());
    }
}
