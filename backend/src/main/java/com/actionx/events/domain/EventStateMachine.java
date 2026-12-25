package com.actionx.events.domain;

import com.actionx.common.api.BusinessException;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;

/**
 * CORPORATE ACTION LIFECYCLE STATE MACHINE
 * 
 * DESIGN RATIONALE:
 * Event status must not be treated as a freely assignable string or unconstrained enum value.
 * In a real-world enterprise asset servicing platform, state transitions follow a strict regulatory
 * and operational lifecycle. For example:
 * - ANNOUNCED -> VALIDATED -> PENDING_APPROVAL -> APPROVED -> PENDING_INSTRUCTION -> INSTRUCTION_RECEIVED -> PENDING_SETTLEMENT -> FULLY_SETTLED -> COMPLETED
 * 
 * INVALID TRANSITIONS (e.g. COMPLETED -> PENDING_APPROVAL or FULLY_SETTLED -> ANNOUNCED)
 * MUST BE REJECTED AT THE DOMAIN LEVEL.
 */
public class EventStateMachine {

    private static final Logger log = LoggerFactory.getLogger(EventStateMachine.class);

    private static final Map<EventStatus, Set<EventStatus>> ALLOWED_TRANSITIONS = Map.ofEntries(
        Map.entry(EventStatus.ANNOUNCED, Set.of(EventStatus.VALIDATED, EventStatus.PENDING_APPROVAL, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.PENDING_VALIDATION, Set.of(EventStatus.VALIDATED, EventStatus.PENDING_APPROVAL, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.VALIDATED, Set.of(EventStatus.PENDING_APPROVAL, EventStatus.APPROVED, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.PENDING_APPROVAL, Set.of(EventStatus.APPROVED, EventStatus.REJECTED, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.APPROVED, Set.of(EventStatus.PENDING_INSTRUCTION, EventStatus.INSTRUCTION_RECEIVED, EventStatus.PENDING_SETTLEMENT, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.PENDING_INSTRUCTION, Set.of(EventStatus.INSTRUCTION_RECEIVED, EventStatus.PARTIALLY_INSTRUCTED, EventStatus.FULLY_INSTRUCTED, EventStatus.PENDING_SETTLEMENT, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.PARTIALLY_INSTRUCTED, Set.of(EventStatus.INSTRUCTION_RECEIVED, EventStatus.FULLY_INSTRUCTED, EventStatus.PENDING_SETTLEMENT, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.FULLY_INSTRUCTED, Set.of(EventStatus.INSTRUCTION_RECEIVED, EventStatus.PENDING_SETTLEMENT, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.INSTRUCTION_RECEIVED, Set.of(EventStatus.PENDING_SETTLEMENT, EventStatus.PARTIALLY_SETTLED, EventStatus.FULLY_SETTLED, EventStatus.CANCELLED, EventStatus.FAILED)),
        Map.entry(EventStatus.PENDING_SETTLEMENT, Set.of(EventStatus.PARTIALLY_SETTLED, EventStatus.FULLY_SETTLED, EventStatus.PENDING_RECONCILIATION, EventStatus.RECONCILIATION_BREAK, EventStatus.FAILED)),
        Map.entry(EventStatus.PARTIALLY_SETTLED, Set.of(EventStatus.FULLY_SETTLED, EventStatus.RECONCILIATION_BREAK, EventStatus.FAILED)),
        Map.entry(EventStatus.FULLY_SETTLED, Set.of(EventStatus.COMPLETED, EventStatus.PENDING_RECONCILIATION, EventStatus.RECONCILIATION_BREAK, EventStatus.FAILED)),
        Map.entry(EventStatus.PENDING_RECONCILIATION, Set.of(EventStatus.RECONCILIATION_BREAK, EventStatus.COMPLETED, EventStatus.FAILED)),
        Map.entry(EventStatus.RECONCILIATION_BREAK, Set.of(EventStatus.COMPLETED, EventStatus.FULLY_SETTLED, EventStatus.FAILED)),
        Map.entry(EventStatus.COMPLETED, Set.of()),
        Map.entry(EventStatus.REJECTED, Set.of()),
        Map.entry(EventStatus.CANCELLED, Set.of()),
        Map.entry(EventStatus.FAILED, Set.of(EventStatus.PENDING_APPROVAL, EventStatus.VALIDATED))
    );

    public static void validateTransition(EventStatus currentStatus, EventStatus targetStatus) {
        if (currentStatus == null || targetStatus == null) return;
        if (currentStatus == targetStatus) return; // Idempotent same-state transition

        Set<EventStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of());
        if (!allowed.contains(targetStatus)) {
            String errorMsg = String.format("Invalid Corporate Action state transition: Cannot change status from %s to %s.", currentStatus, targetStatus);
            log.error("[EventStateMachine] State transition rejected: {} -> {}", currentStatus, targetStatus);
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_STATE_TRANSITION", errorMsg);
        }

        log.info("[EventStateMachine] Valid transition: {} -> {}", currentStatus, targetStatus);
    }
}
