package com.actionx.audit.service;

import com.actionx.audit.domain.AuditRecord;
import com.actionx.audit.repository.AuditRepository;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditRepository auditRepository;

    public AuditService(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    public void record(String entityType, String entityId, String action, String oldValue, String newValue, String reason, String source) {
        auditRepository.save(new AuditRecord(entityType, entityId, action, username(), oldValue, newValue, reason,
                MDC.get("correlationId"), source));
    }

    private String username() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "system" : auth.getName();
    }
}
