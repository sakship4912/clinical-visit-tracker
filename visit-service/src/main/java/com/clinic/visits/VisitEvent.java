package com.clinic.visits;

import java.time.Instant;
import java.util.UUID;

/** What the audit service receives. It holds IDs only, so patient names never enter the queue. */
public record VisitEvent(
        UUID eventId, Long visitId, Long patientId, String actor,
        VisitStatus oldStatus, VisitStatus newStatus, Instant occurredAt) { }
