package com.clinic.visits;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VisitService {
    private final VisitRepository visits;
    private final PatientRepository patients;
    private final OutboxRepository outbox;
    private final ObjectMapper json;
    private final Clock clock;

    public VisitService(VisitRepository visits, PatientRepository patients, OutboxRepository outbox,
                        ObjectMapper json, Clock clock) {
        this.visits = visits;
        this.patients = patients;
        this.outbox = outbox;
        this.json = json;
        this.clock = clock;
    }

    @Transactional
    public Visit schedule(Long patientId, LocalDateTime startsAt, String reason, String actor) {
        if (!patients.existsById(patientId)) {
            throw new ApiExceptions.NotFound("No patient " + patientId);
        }
        if (startsAt.isBefore(LocalDateTime.now(clock))) {
            throw new ApiExceptions.InvalidRequest("A visit can't start in the past");
        }
        Visit visit;
        try {
            // No "does it exist?" check first: two requests could both pass it. The unique constraint decides.
            visit = visits.saveAndFlush(new Visit(patientId, startsAt, reason));
        } catch (DataIntegrityViolationException e) {
            throw new ApiExceptions.Conflict("The patient already has a visit at that time");
        }
        record(visit, null, actor);
        return visit;
    }

    @Transactional
    public Visit changeStatus(Long visitId, VisitStatus newStatus, String actor) {
        Visit visit = visits.findById(visitId)
                .orElseThrow(() -> new ApiExceptions.NotFound("No visit " + visitId));
        VisitStatus oldStatus = visit.getStatus();
        if (oldStatus != VisitStatus.SCHEDULED || newStatus == VisitStatus.SCHEDULED) {
            throw new ApiExceptions.Conflict("Can't change a visit from " + oldStatus + " to " + newStatus);
        }
        visit.setStatus(newStatus);
        visits.save(visit);
        record(visit, oldStatus, actor);
        return visit;
    }

    /** Runs in the caller's transaction, so the visit and its event are saved together or not at all. */
    private void record(Visit visit, VisitStatus oldStatus, String actor) {
        var event = new VisitEvent(UUID.randomUUID(), visit.getId(), visit.getPatientId(), actor,
                oldStatus, visit.getStatus(), clock.instant());
        try {
            outbox.save(new OutboxEvent(json.writeValueAsString(event)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not write the visit event", e);
        }
    }
}
