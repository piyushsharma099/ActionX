package com.actionx.reconciliation.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_breaks")
public class ReconciliationBreak extends BaseEntity {
    private UUID eventId;
    private String breakType;
    @Enumerated(EnumType.STRING)
    private BreakSeverity severity;
    private BigDecimal expectedValue;
    private BigDecimal actualValue;
    private BigDecimal difference;
    @Enumerated(EnumType.STRING)
    private BreakStatus status;
    private String assignedUser;
    private Instant resolvedAt;
    private String resolutionNotes;

    protected ReconciliationBreak() {}
    public ReconciliationBreak(UUID eventId, String breakType, BreakSeverity severity, BigDecimal expectedValue, BigDecimal actualValue) {
        this.eventId = eventId;
        this.breakType = breakType;
        this.severity = severity;
        this.expectedValue = expectedValue;
        this.actualValue = actualValue;
        this.difference = actualValue.subtract(expectedValue);
        this.status = BreakStatus.OPEN;
    }
    private String breakRef;
    private String account;
    private String isin;
    @jakarta.persistence.Column(name = "client_id")
    private UUID clientId;

    public UUID getClientId() { return clientId; }
    public void setClientId(UUID clientId) { this.clientId = clientId; }
    public String getBreakRef() { return breakRef != null ? breakRef : "BRK-" + getId(); }
    public String getAccount() { return account != null ? account : "SAFE-001"; }
    public String getIsin() { return isin != null ? isin : "US0378331005"; }
    public UUID getEventId() { return eventId; }
    public String getBreakType() { return breakType; }
    public BreakSeverity getSeverity() { return severity; }
    public BigDecimal getExpectedValue() { return expectedValue; }
    public BigDecimal getActualValue() { return actualValue; }
    public BigDecimal getDifference() { return difference; }
    public BreakStatus getStatus() { return status; }
    public String getAssignedUser() { return assignedUser; }
    public Instant getResolvedAt() { return resolvedAt; }
    public String getResolutionNotes() { return resolutionNotes; }
    public void assign(String user) { this.assignedUser = user; this.status = BreakStatus.ASSIGNED; }
    public void investigate() { this.status = BreakStatus.INVESTIGATING; }
    public void resolve(String notes) { this.resolutionNotes = notes; this.resolvedAt = Instant.now(); this.status = BreakStatus.RESOLVED; }
    public void waive(String notes) { this.resolutionNotes = notes; this.resolvedAt = Instant.now(); this.status = BreakStatus.WAIVED; }
    public void escalate(String notes) { this.resolutionNotes = notes; this.status = BreakStatus.OPEN; }
    public void updateStatus(BreakStatus status, String notes) {
        this.status = status;
        if (notes != null && !notes.isBlank()) this.resolutionNotes = notes;
        if (status == BreakStatus.RESOLVED || status == BreakStatus.WAIVED) this.resolvedAt = Instant.now();
    }
}
