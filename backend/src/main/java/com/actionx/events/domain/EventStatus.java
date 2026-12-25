package com.actionx.events.domain;

/**
 * CORPORATE ACTION EVENT LIFECYCLE STATES
 * 
 * Primary Lifecycle States:
 * - ANNOUNCED: Event received from SWIFT MT564 market feed.
 * - VALIDATED: Security Master & Account reference data verified.
 * - PENDING_APPROVAL: Operations supervisor review required.
 * - APPROVED: Approved for client instruction & entitlement processing.
 * - PENDING_INSTRUCTION: Awaiting client elections prior to election deadline.
 * - INSTRUCTION_RECEIVED: Client instructions captured and validated.
 * - PENDING_SETTLEMENT: Awaiting market settlement payment date.
 * - PARTIALLY_SETTLED: Partial cash/stock payout received.
 * - FULLY_SETTLED: Full payout settled with custodian.
 * - COMPLETED: Lifecycle finalized and reconciled.
 * 
 * Exception States:
 * - REJECTED: Rejected during approval review.
 * - CANCELLED: Issuer market cancellation.
 * - FAILED: Technical or validation processing failure.
 */
public enum EventStatus {
    ANNOUNCED,
    VALIDATED,
    PENDING_APPROVAL,
    APPROVED,
    PENDING_INSTRUCTION,
    INSTRUCTION_RECEIVED,
    PENDING_SETTLEMENT,
    PARTIALLY_SETTLED,
    FULLY_SETTLED,
    COMPLETED,
    REJECTED,
    CANCELLED,
    FAILED,
    
    // Backward-compatible operational statuses
    PENDING_VALIDATION,
    PARTIALLY_INSTRUCTED,
    FULLY_INSTRUCTED,
    PENDING_RECONCILIATION,
    RECONCILIATION_BREAK
}
