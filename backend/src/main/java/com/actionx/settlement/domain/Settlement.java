package com.actionx.settlement.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "settlements")
public class Settlement extends BaseEntity {
    private UUID eventId;
    private String account;
    private String security;
    private BigDecimal quantity;
    private BigDecimal cashAmount;
    private String currency;
    private LocalDate settlementDate;
    @Enumerated(EnumType.STRING)
    private SettlementStatus status;
    private String settlementReference;

    protected Settlement() {}
    public Settlement(UUID eventId, String account, String security, BigDecimal quantity, BigDecimal cashAmount,
                      String currency, LocalDate settlementDate, SettlementStatus status, String settlementReference) {
        this.eventId = eventId;
        this.account = account;
        this.security = security;
        this.quantity = quantity;
        this.cashAmount = cashAmount;
        this.currency = currency;
        this.settlementDate = settlementDate;
        this.status = status;
        this.settlementReference = settlementReference;
    }
    @jakarta.persistence.Column(name = "client_id")
    private UUID clientId;
    private BigDecimal expectedAmount;
    private BigDecimal actualAmount;

    public UUID getClientId() { return clientId; }
    public void setClientId(UUID clientId) { this.clientId = clientId; }
    public UUID getEventId() { return eventId; }
    public String getAccount() { return account; }
    public String getSecurity() { return security; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getCashAmount() { return cashAmount; }
    public BigDecimal getExpectedAmount() { return expectedAmount != null ? expectedAmount : cashAmount; }
    public BigDecimal getActualAmount() { return actualAmount != null ? actualAmount : cashAmount; }
    public String getCurrency() { return currency; }
    public LocalDate getSettlementDate() { return settlementDate; }
    public SettlementStatus getStatus() { return status; }
    public String getSettlementReference() { return settlementReference; }
    public void updateStatus(SettlementStatus status) { this.status = status; }
}
