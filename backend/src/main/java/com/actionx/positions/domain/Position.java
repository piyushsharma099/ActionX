package com.actionx.positions.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "positions")
public class Position extends BaseEntity {

    @Column(nullable = false)
    private String account;

    @Column(name = "account_id")
    private UUID accountId;

    @Column(name = "client_id")
    private UUID clientId;

    @Column(name = "client_ref", length = 120)
    private String clientRef;

    @Column(name = "security_id")
    private UUID securityId;

    @Column(nullable = false)
    private String isin;

    @Column(name = "quantity", precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "available_quantity", precision = 19, scale = 4)
    private BigDecimal availableQuantity;

    @Column(name = "blocked_quantity", precision = 19, scale = 4)
    private BigDecimal blockedQuantity;

    @Column(name = "lent_quantity", precision = 19, scale = 4)
    private BigDecimal lentQuantity;

    @Column(name = "borrowed_quantity", precision = 19, scale = 4)
    private BigDecimal borrowedQuantity;

    @Column(name = "settled_quantity", precision = 19, scale = 4)
    private BigDecimal settledQuantity;

    @Column(name = "unsettled_quantity", precision = 19, scale = 4)
    private BigDecimal unsettledQuantity;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal eligibleQuantity;

    @Column(nullable = false)
    private LocalDate positionDate;

    @Column(length = 8)
    private String currency = "USD";

    private String source;

    protected Position() {}

    public Position(String account, String isin, BigDecimal eligibleQuantity, LocalDate positionDate, String source) {
        this.account = account;
        this.isin = isin;
        this.eligibleQuantity = eligibleQuantity;
        this.quantity = eligibleQuantity;
        this.availableQuantity = eligibleQuantity;
        this.positionDate = positionDate != null ? positionDate : LocalDate.now();
        this.source = source != null ? source : "MANUAL";
    }

    public Position(String account, UUID accountId, UUID clientId, String clientRef, UUID securityId, String isin,
                    BigDecimal quantity, BigDecimal availableQuantity, LocalDate positionDate, String currency, String source) {
        this.account = account;
        this.accountId = accountId;
        this.clientId = clientId;
        this.clientRef = clientRef;
        this.securityId = securityId;
        this.isin = isin;
        this.quantity = quantity;
        this.availableQuantity = availableQuantity != null ? availableQuantity : quantity;
        this.eligibleQuantity = quantity;
        this.positionDate = positionDate != null ? positionDate : LocalDate.now();
        this.currency = currency != null ? currency : "USD";
        this.source = source != null ? source : "MANUAL";
    }

    public String getAccount() { return account; }
    public UUID getAccountId() { return accountId; }
    public UUID getClientId() { return clientId; }
    public String getClientRef() { return clientRef; }
    public UUID getSecurityId() { return securityId; }
    public String getIsin() { return isin; }
    public BigDecimal getQuantity() { return quantity != null ? quantity : eligibleQuantity; }
    public BigDecimal getAvailableQuantity() { return availableQuantity != null ? availableQuantity : getQuantity(); }
    public BigDecimal getBlockedQuantity() { return blockedQuantity != null ? blockedQuantity : BigDecimal.ZERO; }
    public BigDecimal getLentQuantity() { return lentQuantity != null ? lentQuantity : BigDecimal.ZERO; }
    public BigDecimal getBorrowedQuantity() { return borrowedQuantity != null ? borrowedQuantity : BigDecimal.ZERO; }
    public BigDecimal getSettledQuantity() { return settledQuantity != null ? settledQuantity : getQuantity(); }
    public BigDecimal getUnsettledQuantity() { return unsettledQuantity != null ? unsettledQuantity : BigDecimal.ZERO; }
    public BigDecimal getEligibleQuantity() { return eligibleQuantity != null ? eligibleQuantity : quantity; }
    public LocalDate getPositionDate() { return positionDate; }
    public String getCurrency() { return currency != null ? currency : "USD"; }
    public String getSource() { return source; }

    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public void setClientId(UUID clientId) { this.clientId = clientId; }
    public void setClientRef(String clientRef) { this.clientRef = clientRef; }
    public void setSecurityId(UUID securityId) { this.securityId = securityId; }
}
