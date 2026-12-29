package com.clinic.audit;

import java.time.Instant;
import java.util.UUID;

/** The message sent by the visit service. The two services share this format, not code or a database. */
public record VisitEvent(
        UUID eventId, Long visitId, Long patientId, String actor,
        String oldStatus, String newStatus, Instant occurredAt) { }
