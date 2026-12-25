package com.actionx.entitlements.service;

import com.actionx.audit.service.AuditService;
import com.actionx.entitlements.domain.Entitlement;
import com.actionx.entitlements.repository.EntitlementRepository;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.domain.EventStatus;
import com.actionx.events.repository.EventRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EntitlementCalculationService {
    private final EntitlementRepository entitlements;
    private final EventRepository events;
    private final AuditService audit;

    public EntitlementCalculationService(EntitlementRepository entitlements, EventRepository events, AuditService audit) {
        this.entitlements = entitlements;
        this.events = events;
        this.audit = audit;
    }

    @Transactional
    public List<Entitlement> calculate(UUID eventId) {
        CorporateActionEvent event = events.findById(eventId).orElseThrow();
        if (!entitlements.findByEventId(eventId).isEmpty()) {
            return entitlements.findByEventId(eventId);
        }
        BigDecimal rate = new BigDecimal("0.50");
        List<BigDecimal> quantities = List.of(new BigDecimal("17500"), new BigDecimal("8200"), new BigDecimal("1250"));
        List<Entitlement> created = quantities.stream().map(qty -> {
            BigDecimal gross = qty.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            BigDecimal tax = gross.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal withholding = gross.multiply(new BigDecimal("0.02")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal net = gross.subtract(tax).subtract(withholding);
            return new Entitlement(eventId, "ACCT-" + qty.intValue(), event.getIsin(), qty, rate, gross, tax, withholding, net, event.getCurrency());
        }).toList();
        List<Entitlement> saved = entitlements.saveAll(created);
        event.updateStatus(EventStatus.PENDING_SETTLEMENT);
        audit.record("EVENT", event.getEventRef(), "ENTITLEMENT_CALCULATED", null, "accounts=" + saved.size(), "Calculated portfolio entitlements", "entitlement-service");
        return saved;
    }
}
