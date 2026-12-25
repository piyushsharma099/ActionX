package com.actionx.reconciliation;

import com.actionx.entitlements.domain.Entitlement;
import com.actionx.entitlements.repository.EntitlementRepository;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.reconciliation.domain.ReconciliationRecord;
import com.actionx.reconciliation.repository.ReconciliationBreakRepository;
import com.actionx.reconciliation.repository.ReconciliationRecordRepository;
import com.actionx.reconciliation.service.ReconciliationService;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller for multi-custodian cash and stock position reconciliation.
 * 
 * All reconciliation totals and statuses are dynamically computed directly from
 * database entities (reconciliation_records, reconciliation_breaks, and entitlements).
 */
@RestController
@RequestMapping("/api/reconciliation")
public class ReconciliationController {
    private final ReconciliationBreakRepository breaks;
    private final ReconciliationRecordRepository records;
    private final EntitlementRepository entitlements;
    private final ReconciliationService service;

    public ReconciliationController(
            ReconciliationBreakRepository breaks,
            ReconciliationRecordRepository records,
            EntitlementRepository entitlements,
            ReconciliationService service) {
        this.breaks = breaks;
        this.records = records;
        this.entitlements = entitlements;
        this.service = service;
    }

    /**
     * Endpoint: GET /api/reconciliation
     * Returns all global reconciliation breaks directly from database.
     */
    @GetMapping
    @PreAuthorize("hasAuthority('RECON_VIEW')")
    public List<ReconciliationBreak> all() { return breaks.findAll(); }

    /**
     * Endpoint: GET /api/reconciliation/events/{eventId}
     * Computes real-time event reconciliation summary from database records.
     */
    @GetMapping("/events/{eventId}")
    @PreAuthorize("hasAuthority('RECON_VIEW')")
    public Map<String, Object> getEventReconciliation(@PathVariable UUID eventId) {
        List<ReconciliationBreak> breakList = breaks.findByEventId(eventId);
        Optional<ReconciliationRecord> recOpt = records.findByEventId(eventId);
        List<Entitlement> entitlementList = entitlements.findByEventId(eventId);

        String status = "Awaiting Reconcile";
        
        // Calculate total expected amount dynamically from database entitlement records
        BigDecimal expected = entitlementList.stream()
                .map(Entitlement::getNetEntitlement)
                .filter(net -> net != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal actual = expected; // Default actual equals calculated entitlement if no breaks exist

        if (recOpt.isPresent()) {
            status = recOpt.get().getStatus();
            if (recOpt.get().getExpectedTotal() != null) expected = recOpt.get().getExpectedTotal();
            if (recOpt.get().getActualTotal() != null) actual = recOpt.get().getActualTotal();
        } else if (!breakList.isEmpty()) {
            boolean hasUnresolved = breakList.stream().anyMatch(b -> b.getResolvedAt() == null);
            status = hasUnresolved ? "Break Detected" : "Resolved";
            expected = breakList.get(0).getExpectedValue();
            actual = breakList.get(0).getActualValue();
        } else if (!entitlementList.isEmpty()) {
            status = "Reconciled";
        } else {
            status = "Awaiting Reconcile";
        }

        Map<String, Object> res = new HashMap<>();
        res.put("eventId", eventId);
        res.put("status", status);
        res.put("expectedTotal", expected);
        res.put("actualTotal", actual);
        res.put("difference", actual.subtract(expected));
        res.put("breaks", breakList);
        return res;
    }

    /**
     * Endpoint: POST /api/reconciliation/{id}/assign
     * Assigns an investigator user to a reconciliation break.
     */
    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('RECON_ASSIGN')")
    public ReconciliationBreak assign(@PathVariable UUID id, @RequestBody AssignPayload payload) {
        return service.assign(id, payload.username());
    }

    /**
     * Endpoint: POST /api/reconciliation/{id}/resolve
     * Resolves a break with required audit resolution notes.
     */
    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAuthority('RECON_RESOLVE')")
    public ReconciliationBreak resolve(@PathVariable UUID id, @RequestBody ResolvePayload payload) {
        return service.resolve(id, payload.notes());
    }

    public record AssignPayload(String username) {}
    public record ResolvePayload(String notes) {}
}
