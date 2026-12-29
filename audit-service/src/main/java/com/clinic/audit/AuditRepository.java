package com.clinic.audit;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** Extends the empty Repository, not JpaRepository, so that no delete method exists. */
public interface AuditRepository extends Repository<AuditEntry, Long> {
    AuditEntry save(AuditEntry entry);
    boolean existsByEventId(UUID eventId);
    List<AuditEntry> findByVisitIdOrderByOccurredAt(Long visitId);
}
