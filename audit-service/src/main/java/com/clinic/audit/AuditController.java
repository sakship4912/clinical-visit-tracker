package com.clinic.audit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuditController {
    private final AuditRepository audit;

    public AuditController(AuditRepository audit) {
        this.audit = audit;
    }

    @GetMapping("/api/audit")
    public List<AuditEntry> history(@RequestParam Long visitId) {
        return audit.findByVisitIdOrderByOccurredAt(visitId);
    }
}
