package com.actionx.reconciliation.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_records")
public class ReconciliationRecord extends BaseEntity {
    @Column(nullable = false)
    private UUID eventId;

    private BigDecimal expectedTotal;
    private BigDecimal actualTotal;

    @Column(nullable = false)
    private String status; // "Awaiting Reconcile", "Reconciled", "Break Detected", "In Progress", "Resolved"

    protected ReconciliationRecord() {}

    public ReconciliationRecord(UUID eventId, BigDecimal expectedTotal, BigDecimal actualTotal, String status) {
        this.eventId = eventId;
        this.expectedTotal = expectedTotal;
        this.actualTotal = actualTotal;
        this.status = status != null ? status : "Awaiting Reconcile";
    }

    public UUID getEventId() { return eventId; }
    public BigDecimal getExpectedTotal() { return expectedTotal; }
    public BigDecimal getActualTotal() { return actualTotal; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
