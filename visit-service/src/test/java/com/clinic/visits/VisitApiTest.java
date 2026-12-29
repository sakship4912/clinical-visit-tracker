package com.clinic.visits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(username = "scheduler", roles = "SCHEDULER")
class VisitApiTest {
    @Autowired MockMvc mvc;
    @Autowired PatientRepository patients;
    @Autowired VisitRepository visits;
    @Autowired OutboxRepository outbox;
    Long patientId;
    LocalDateTime nextWeek = LocalDate.now().plusDays(7).atTime(10, 0);

    @BeforeEach
    void addPatient() {
        patientId = patients.save(new Patient(null, "Asha", "Rao", "female", LocalDate.of(1990, 4, 12))).getId();
    }

    String body(LocalDateTime when, String reason) {
        return "{\"patientId\": %d, \"startsAt\": \"%s\", \"reason\": \"%s\"}".formatted(patientId, when, reason);
    }

    @Test
    void createsAVisitThenRejectsTheSameSlot() throws Exception {
        mvc.perform(post("/api/visits").contentType(MediaType.APPLICATION_JSON).content(body(nextWeek, "Follow-up")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
        mvc.perform(post("/api/visits").contentType(MediaType.APPLICATION_JSON).content(body(nextWeek, "Follow-up")))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsABlankReason() throws Exception {
        mvc.perform(post("/api/visits").contentType(MediaType.APPLICATION_JSON).content(body(nextWeek, "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cancelsAVisit() throws Exception {
        Long id = visits.save(new Visit(patientId, nextWeek, "Follow-up")).getId();
        mvc.perform(patch("/api/visits/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void listsVisitsEarliestFirst() throws Exception {
        visits.save(new Visit(patientId, nextWeek.plusDays(1), "Second"));
        visits.save(new Visit(patientId, nextWeek, "First"));
        mvc.perform(get("/api/patients/" + patientId + "/visits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reason").value("First"))
                .andExpect(jsonPath("$[1].reason").value("Second"));
    }

    @Test
    void servesAFhirPatient() throws Exception {
        mvc.perform(get("/fhir/Patient/" + patientId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Patient"))
                .andExpect(jsonPath("$.name[0].given[0]").value("Asha"))
                .andExpect(jsonPath("$.birthDate").value("1990-04-12"));
        mvc.perform(get("/fhir/Patient/999999")).andExpect(status().isNotFound());
    }

    @Test
    void freesTheSlotAfterACancellation() throws Exception {
        Visit visit = visits.saveAndFlush(new Visit(patientId, nextWeek, "Follow-up"));
        visit.setStatus(VisitStatus.CANCELLED);
        visits.saveAndFlush(visit);
        mvc.perform(post("/api/visits").contentType(MediaType.APPLICATION_JSON).content(body(nextWeek, "Follow-up")))
                .andExpect(status().isCreated());
    }

    @Test
    void savesAnEventWithIdsButNoPatientName() throws Exception {
        mvc.perform(post("/api/visits").contentType(MediaType.APPLICATION_JSON).content(body(nextWeek, "Follow-up")))
                .andExpect(status().isCreated());
        String payload = outbox.findTop100ByPublishedAtIsNullOrderById().getLast().getPayload();
        assertThat(payload).contains("\"actor\":\"scheduler\"", "\"newStatus\":\"SCHEDULED\"").doesNotContain("Asha", "Rao");
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void viewerCanReadButNotWrite() throws Exception {
        mvc.perform(get("/api/patients/" + patientId + "/visits")).andExpect(status().isOk());
        mvc.perform(post("/api/visits").contentType(MediaType.APPLICATION_JSON).content(body(nextWeek, "Follow-up")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void rejectsAnonymousUsers() throws Exception {
        mvc.perform(get("/fhir/Patient/" + patientId)).andExpect(status().isUnauthorized());
    }
}
