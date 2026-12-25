package com.actionx.audit;

import com.actionx.audit.domain.AuditRecord;
import com.actionx.audit.repository.AuditRepository;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit")
public class AuditController {
    private final AuditRepository auditRepository;

    public AuditController(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    List<AuditRecord> audit(@RequestParam(required = false) String entityType, @RequestParam(required = false) String entityId) {
        if (entityType != null && entityId != null) {
            return auditRepository.findTop50ByEntityTypeAndEntityIdOrderByOccurredAtDesc(entityType, entityId);
        }
        return auditRepository.findTop50ByOrderByOccurredAtDesc();
    }
}
