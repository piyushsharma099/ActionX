package com.actionx.reconciliation.service;

import com.actionx.audit.service.AuditService;
import com.actionx.common.api.BusinessException;
import com.actionx.events.domain.EventStatus;
import com.actionx.events.repository.EventRepository;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.reconciliation.repository.ReconciliationBreakRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReconciliationService {
    private final ReconciliationBreakRepository breaks;
    private final EventRepository events;
    private final AuditService audit;

    public ReconciliationService(ReconciliationBreakRepository breaks, EventRepository events, AuditService audit) {
        this.breaks = breaks;
        this.events = events;
        this.audit = audit;
    }

    @Transactional
    public ReconciliationBreak assign(UUID id, String username) {
        ReconciliationBreak brk = breaks.findById(id).orElseThrow();
        brk.assign(username);
        audit.record("RECONCILIATION_BREAK", id.toString(), "RECONCILIATION_ASSIGNED", null, username, "Break assigned", "reconciliation-service");
        return brk;
    }

    @Transactional
    public ReconciliationBreak resolve(UUID id, String notes) {
        if (notes == null || notes.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "RESOLUTION_NOTES_REQUIRED", "Resolution notes are required before resolving a reconciliation break");
        }
        ReconciliationBreak brk = breaks.findById(id).orElseThrow();
        brk.resolve(notes);
        events.findById(brk.getEventId()).ifPresent(event -> event.updateStatus(EventStatus.COMPLETED));
        audit.record("RECONCILIATION_BREAK", id.toString(), "RECONCILIATION_RESOLVED", null, notes, "Break resolved", "reconciliation-service");
        return brk;
    }
}
