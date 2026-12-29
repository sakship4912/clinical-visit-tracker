package com.clinic.audit;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Who changed which visit, when, and from what to what. There are no setters: entries never change. */
@Entity
@Immutable
public class AuditEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID eventId;
    private Long visitId;
    private Long patientId;
    private String actor;
    private String oldStatus;
    private String newStatus;
    private Instant occurredAt;
    private Instant recordedAt;

    protected AuditEntry() { }

    public AuditEntry(VisitEvent event, Instant recordedAt) {
        this.eventId = event.eventId();
        this.visitId = event.visitId();
        this.patientId = event.patientId();
        this.actor = event.actor();
        this.oldStatus = event.oldStatus();
        this.newStatus = event.newStatus();
        this.occurredAt = event.occurredAt();
        this.recordedAt = recordedAt;
    }

    public UUID getEventId() { return eventId; }
    public Long getVisitId() { return visitId; }
    public Long getPatientId() { return patientId; }
    public String getActor() { return actor; }
    public String getOldStatus() { return oldStatus; }
    public String getNewStatus() { return newStatus; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getRecordedAt() { return recordedAt; }
}
