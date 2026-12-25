package com.actionx.batch.processor;

import com.actionx.entitlements.domain.Entitlement;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.repository.EventRepository;
import com.actionx.positions.domain.Position;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;

/**
 * Spring Batch ItemProcessor for calculating corporate action entitlements.
 * 
 * Process:
 * - Reads individual custody Position items from PostgreSQL.
 * - Resolves the associated CorporateActionEvent by ISIN.
 * - Computes Gross Entitlement = (Eligible Quantity * Rate per Share).
 * - Computes Tax Withholding (default 30% rate for cross-border dividend actions).
 * - Computes Net Payout = Gross Entitlement - Tax Withholding.
 * - Produces an immutable Entitlement entity ready for chunk writing.
 * 
 * WHY SPRING BATCH FOR ENTITLEMENTS (VS KAFKA):
 * Entitlement calculation is a deterministic bulk batch operation executed on Record Date close-of-business.
 * Processing millions of positions requires chunk-oriented transactional boundaries (e.g. 50 items per chunk)
 * with restartability and commit checkpoints, avoiding message queue overhead and out-of-order execution issues.
 */
public class EntitlementItemProcessor implements ItemProcessor<Position, Entitlement> {
    private static final Logger log = LoggerFactory.getLogger(EntitlementItemProcessor.class);
    private final EventRepository eventRepository;

    public EntitlementItemProcessor(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public Entitlement process(Position position) throws Exception {
        if (position == null || position.getIsin() == null || position.getEligibleQuantity() == null) {
            log.warn("Skipping invalid position record: {}", position);
            return null;
        }

        Optional<CorporateActionEvent> eventOpt = eventRepository.findByIsin(position.getIsin())
                .stream().findFirst();

        if (eventOpt.isEmpty()) {
            log.warn("Skipping position for account {}: No active Corporate Action Event found for ISIN {}",
                    position.getAccount(), position.getIsin());
            return null;
        }

        CorporateActionEvent event = eventOpt.get();
        BigDecimal eligibleQty = position.getEligibleQuantity();
        BigDecimal rate = new BigDecimal("0.25"); // Default cash dividend rate $0.25 per share
        BigDecimal taxRate = new BigDecimal("0.30"); // 30% statutory withholding tax rate

        BigDecimal grossEntitlement = eligibleQty.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = grossEntitlement.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netEntitlement = grossEntitlement.subtract(taxAmount).setScale(2, RoundingMode.HALF_UP);

        Entitlement entitlement = new Entitlement(
                event.getId(),
                position.getAccount(),
                position.getIsin(),
                eligibleQty,
                rate,
                grossEntitlement,
                taxAmount,
                BigDecimal.ZERO,
                netEntitlement,
                "USD"
        );

        log.debug("Calculated Entitlement for Account {}: Gross={}, Tax={}, Net={}",
                position.getAccount(), grossEntitlement, taxAmount, netEntitlement);

        return entitlement;
    }
}
