package com.actionx.entitlements.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "entitlements")
public class Entitlement extends BaseEntity {
    private UUID eventId;
    private String account;
    private String security;
    private BigDecimal eligibleQuantity;
    private BigDecimal rate;
    private BigDecimal grossEntitlement;
    private BigDecimal tax;
    private BigDecimal withholding;
    private BigDecimal netEntitlement;
    private String currency;

    protected Entitlement() {}
    public Entitlement(UUID eventId, String account, String security, BigDecimal eligibleQuantity, BigDecimal rate,
                       BigDecimal grossEntitlement, BigDecimal tax, BigDecimal withholding, BigDecimal netEntitlement, String currency) {
        this.eventId = eventId;
        this.account = account;
        this.security = security;
        this.eligibleQuantity = eligibleQuantity;
        this.rate = rate;
        this.grossEntitlement = grossEntitlement;
        this.tax = tax;
        this.withholding = withholding;
        this.netEntitlement = netEntitlement;
        this.currency = currency;
    }
    @jakarta.persistence.Column(name = "client_id")
    private UUID clientId;

    public UUID getClientId() { return clientId; }
    public void setClientId(UUID clientId) { this.clientId = clientId; }
    public UUID getEventId() { return eventId; }
    public String getAccount() { return account; }
    public String getSecurity() { return security; }
    public BigDecimal getEligibleQuantity() { return eligibleQuantity; }
    public BigDecimal getRate() { return rate; }
    public BigDecimal getGrossEntitlement() { return grossEntitlement; }
    public BigDecimal getTax() { return tax; }
    public BigDecimal getWithholding() { return withholding; }
    public BigDecimal getNetEntitlement() { return netEntitlement; }
    public BigDecimal getGrossCashAmount() { return grossEntitlement; }
    public BigDecimal getTaxDeducted() { return tax; }
    public BigDecimal getNetCashAmount() { return netEntitlement; }
    public String getCurrency() { return currency; }
}
