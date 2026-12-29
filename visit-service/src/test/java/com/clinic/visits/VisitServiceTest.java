package com.clinic.visits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class VisitServiceTest {
    static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 9, 0);
    static final LocalDateTime TOMORROW = NOW.plusDays(1);

    VisitRepository visits = mock(VisitRepository.class);
    PatientRepository patients = mock(PatientRepository.class);
    OutboxRepository outbox = mock(OutboxRepository.class);
    ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    VisitService service = new VisitService(visits, patients, outbox, json,
            Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    @BeforeEach
    void setUp() {
        lenient().when(patients.existsById(1L)).thenReturn(true);
        lenient().when(patients.findById(1L)).thenReturn(Optional.of(new Patient(1L, "Asha", "Rao", "female", null)));
        lenient().when(visits.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        lenient().when(visits.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void schedulesAVisit() {
        Visit visit = service.schedule(1L, TOMORROW, "Follow-up", "scheduler");

        assertThat(visit.getStatus()).isEqualTo(VisitStatus.SCHEDULED);
        assertThat(visit.getPatientId()).isEqualTo(1L);
        assertThat(visit.getStartsAt()).isEqualTo(TOMORROW);
        verify(visits).saveAndFlush(any());
        verify(outbox).save(any());
    }

    @Test
    void rejectsAnUnknownPatient() {
        assertThatThrownBy(() -> service.schedule(99L, TOMORROW, "Follow-up", "scheduler")).isInstanceOf(ApiExceptions.NotFound.class);
        verify(outbox, never()).save(any());
    }

    @Test
    void rejectsATimeInThePast() {
        assertThatThrownBy(() -> service.schedule(1L, NOW.minusMinutes(1), "Follow-up", "scheduler"))
                .isInstanceOf(ApiExceptions.InvalidRequest.class);
        verify(outbox, never()).save(any());
    }

    @Test
    void rejectsADoubleBooking() {
        when(visits.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("one_scheduled_visit_per_slot"));

        assertThatThrownBy(() -> service.schedule(1L, TOMORROW, "Follow-up", "scheduler")).isInstanceOf(ApiExceptions.Conflict.class);
        verify(outbox, never()).save(any());
    }

    @Test
    void completesAScheduledVisit() {
        when(visits.findById(5L)).thenReturn(Optional.of(new Visit(1L, TOMORROW, "Follow-up")));

        assertThat(service.changeStatus(5L, VisitStatus.COMPLETED, "scheduler").getStatus()).isEqualTo(VisitStatus.COMPLETED);
    }

    @Test
    void cannotReopenACancelledVisit() {
        Visit cancelled = new Visit(1L, TOMORROW, "Follow-up");
        cancelled.setStatus(VisitStatus.CANCELLED);
        when(visits.findById(5L)).thenReturn(Optional.of(cancelled));

        assertThatThrownBy(() -> service.changeStatus(5L, VisitStatus.SCHEDULED, "scheduler")).isInstanceOf(ApiExceptions.Conflict.class);
        assertThatThrownBy(() -> service.changeStatus(5L, VisitStatus.COMPLETED, "scheduler")).isInstanceOf(ApiExceptions.Conflict.class);
        assertThat(cancelled.getStatus()).isEqualTo(VisitStatus.CANCELLED);
    }

    @Test
    void rejectsAnUnknownVisit() {
        when(visits.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus(404L, VisitStatus.CANCELLED, "scheduler")).isInstanceOf(ApiExceptions.NotFound.class);
    }
}
