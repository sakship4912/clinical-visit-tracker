package com.clinic.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "AUDITOR")
class AuditServiceTest {
    @Autowired MockMvc mvc;
    @Autowired VisitEventListener listener;
    @Autowired AuditRepository audit;

    /** The exact text the visit service sends. */
    String message(UUID eventId, String oldStatus, String newStatus, String time) {
        return """
                {"eventId":"%s","visitId":5,"patientId":1,"actor":"scheduler","oldStatus":%s,"newStatus":"%s","occurredAt":"%s"}
                """.formatted(eventId, oldStatus, newStatus, time);
    }

    @Test
    void recordsWhoChangedWhatInOrder() throws Exception {
        listener.onVisitChanged(message(UUID.randomUUID(), "\"SCHEDULED\"", "CANCELLED", "2027-01-04T10:00:00Z"));
        listener.onVisitChanged(message(UUID.randomUUID(), "null", "SCHEDULED", "2027-01-04T09:00:00Z"));

        mvc.perform(get("/api/audit").param("visitId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].newStatus").value("SCHEDULED"))
                .andExpect(jsonPath("$[0].actor").value("scheduler"))
                .andExpect(jsonPath("$[1].oldStatus").value("SCHEDULED"))
                .andExpect(jsonPath("$[1].newStatus").value("CANCELLED"));
    }

    @Test
    void ignoresARepeatedEvent() throws Exception {
        String message = message(UUID.randomUUID(), "null", "SCHEDULED", "2027-01-04T09:00:00Z");
        listener.onVisitChanged(message);
        listener.onVisitChanged(message);
        assertThat(audit.findByVisitIdOrderByOccurredAt(5L)).hasSize(1);
    }

    @Test
    void failsOnAMessageItCannotRead() {
        assertThatThrownBy(() -> listener.onVisitChanged("not json")).isInstanceOf(JsonProcessingException.class);
    }

    @Test
    void hasNoWayToDelete() throws Exception {
        mvc.perform(delete("/api/audit").param("visitId", "5")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SCHEDULER")
    void otherRolesCannotReadTheLog() throws Exception {
        mvc.perform(get("/api/audit").param("visitId", "5")).andExpect(status().isForbidden());
    }
}
