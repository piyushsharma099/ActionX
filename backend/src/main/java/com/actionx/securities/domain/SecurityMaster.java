package com.actionx.securities.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/**
 * ActionX Security Master Reference Entity.
 * 
 * The Security Master serves as the single source of truth for security reference data
 * (ISIN, Security ID, Ticker, Name, Issuer, Currency, Country, Market).
 * 
 * SWIFT MT564 message ingestion verifies that the target ISIN exists and is ACTIVE
 * before creating Corporate Action events.
 */
@Entity
@Table(name = "securities")
public class SecurityMaster {

    @Id
    private UUID id;

    @Version
    private Long version;

    @Column(name = "security_id", length = 120)
    private String securityId;

    @Column(name = "isin", nullable = false, unique = true, length = 32)
    private String isin;

    @Column(name = "ticker", length = 32)
    private String ticker;

    @Column(name = "security_name", nullable = false, length = 255)
    private String securityName;

    @Column(name = "issuer", length = 255)
    private String issuer;

    @Column(name = "security_type", length = 80)
    private String securityType;

    @Column(name = "currency", length = 8)
    private String currency;

    @Column(name = "country", length = 32)
    private String country;

    @Column(name = "market", length = 32)
    private String market;

    @Column(name = "status", length = 32)
    private String status = "ACTIVE";

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    public SecurityMaster() {}

    public SecurityMaster(String securityId, String isin, String ticker, String securityName,
                          String issuer, String securityType, String currency, String country,
                          String market, String status) {
        this.id = UUID.randomUUID();
        this.securityId = securityId != null ? securityId : "SEC-" + isin;
        this.isin = isin;
        this.ticker = ticker;
        this.securityName = securityName;
        this.issuer = issuer != null ? issuer : securityName;
        this.securityType = securityType != null ? securityType : "EQUITY";
        this.currency = currency != null ? currency : "USD";
        this.country = country != null ? country : "US";
        this.market = market != null ? market : "US";
        this.status = status != null ? status : "ACTIVE";
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public String getSecurityId() { return securityId != null ? securityId : "SEC-" + isin; }
    public void setSecurityId(String securityId) { this.securityId = securityId; }

    public String getIsin() { return isin; }
    public void setIsin(String isin) { this.isin = isin; }

    public String getTicker() { return ticker; }
    public void setTicker(String ticker) { this.ticker = ticker; }

    public String getSecurityName() { return securityName; }
    public void setSecurityName(String securityName) { this.securityName = securityName; }

    public String getIssuer() { return issuer; }
    public void setIssuer(String issuer) { this.issuer = issuer; }

    public String getSecurityType() { return securityType != null ? securityType : "EQUITY"; }
    public void setSecurityType(String securityType) { this.securityType = securityType; }

    public String getCurrency() { return currency != null ? currency : "USD"; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getCountry() { return country != null ? country : "US"; }
    public void setCountry(String country) { this.country = country; }

    public String getMarket() { return market != null ? market : "US"; }
    public void setMarket(String market) { this.market = market; }

    public String getStatus() { return status != null ? status : "ACTIVE"; }
    public void setStatus(String status) { 
        this.status = status; 
        this.updatedAt = Instant.now();
    }

    public Instant getCreatedAt() { return createdAt != null ? createdAt : Instant.now(); }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt != null ? updatedAt : Instant.now(); }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(getStatus());
    }
}
