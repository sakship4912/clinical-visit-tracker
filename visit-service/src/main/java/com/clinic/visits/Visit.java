package com.clinic.visits;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Visit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long patientId;
    private LocalDateTime startsAt;
    private String reason;
    @Enumerated(EnumType.STRING)
    private VisitStatus status;
    private LocalDateTime bookedSlot;
    @Version
    private long version;

    protected Visit() { }

    public Visit(Long patientId, LocalDateTime startsAt, String reason) {
        this.patientId = patientId;
        this.startsAt = startsAt;
        this.reason = reason;
        setStatus(VisitStatus.SCHEDULED);
    }

    public Long getId() { return id; }
    public Long getPatientId() { return patientId; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public String getReason() { return reason; }
    public VisitStatus getStatus() { return status; }

    /** Also books or frees the slot: see the unique constraint in V1__create_tables.sql. */
    public final void setStatus(VisitStatus status) {
        this.status = status;
        this.bookedSlot = status == VisitStatus.SCHEDULED ? startsAt : null;
    }
}
