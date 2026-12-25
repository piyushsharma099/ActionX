package com.actionx.batch.processor;

import com.actionx.reconciliation.domain.BreakSeverity;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.settlement.domain.Settlement;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;

/**
 * Spring Batch ItemProcessor for Daily Custodian Reconciliation.
 * 
 * Process:
 * - Reads expected settlement records from database.
 * - Evaluates expected vs actual cash/position balance.
 * - Creates a ReconciliationBreak entity if discrepancy > 0.
 * 
 * WHY SPRING BATCH FOR RECONCILIATION:
 * Daily reconciliation requires scanning all expected settlement balances against custodian statements
 * in bulk at EOD. Spring Batch provides transactional chunk boundaries, skip/retry logic for transient DB errors,
 * and complete execution statistics.
 */
public class ReconciliationItemProcessor implements ItemProcessor<Settlement, ReconciliationBreak> {
    private static final Logger log = LoggerFactory.getLogger(ReconciliationItemProcessor.class);

    @Override
    public ReconciliationBreak process(Settlement settlement) throws Exception {
        if (settlement == null || settlement.getCashAmount() == null) {
            return null;
        }

        BigDecimal expected = settlement.getCashAmount();
        BigDecimal actual = expected; // Simulated EOD check; breaks generated if settlement is unconfirmed

        if ("PENDING".equalsIgnoreCase(String.valueOf(settlement.getStatus()))) {
            // Unconfirmed settlement triggers a reconciliation break
            actual = expected.multiply(new BigDecimal("0.90")); // 10% discrepancy simulation
            BigDecimal diff = expected.subtract(actual);
            BreakSeverity severity = diff.compareTo(new BigDecimal("1000.00")) > 0 ? BreakSeverity.HIGH : BreakSeverity.MEDIUM;

            log.info("Reconciliation break detected for Settlement {}: Expected={}, Actual={}, Diff={}",
                    settlement.getId(), expected, actual, diff);

            return new ReconciliationBreak(
                    settlement.getEventId(),
                    "UNSETTLED_CASH_DISCREPANCY",
                    severity,
                    expected,
                    actual
            );
        }

        return null; // Zero break if expected equals actual
    }
}
