package com.actionx.clients.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account extends BaseEntity {

    @Column(name = "account_id", nullable = false, unique = true, length = 120)
    private String accountId;

    @Column(name = "client_id")
    private UUID clientId;

    @Column(name = "client_ref", length = 120)
    private String clientRef;

    @Column(name = "account_type", nullable = false, length = 80)
    private String accountType;

    @Column(name = "account_number", nullable = false, length = 120)
    private String accountNumber;

    @Column(name = "currency", nullable = false, length = 8)
    private String currency = "USD";

    @Column(name = "custodian_id", length = 120)
    private String custodianId;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";

    protected Account() {}

    public Account(String accountId, UUID clientId, String clientRef, String accountType, String accountNumber, String currency, String custodianId, String status) {
        this.accountId = accountId;
        this.clientId = clientId;
        this.clientRef = clientRef;
        this.accountType = accountType;
        this.accountNumber = accountNumber;
        this.currency = currency != null ? currency : "USD";
        this.custodianId = custodianId;
        this.status = status != null ? status : "ACTIVE";
    }

    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }

    public UUID getClientId() { return clientId; }
    public void setClientId(UUID clientId) { this.clientId = clientId; }

    public String getClientRef() { return clientRef; }
    public void setClientRef(String clientRef) { this.clientRef = clientRef; }

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public String getCurrency() { return currency != null ? currency : "USD"; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getCustodianId() { return custodianId; }
    public void setCustodianId(String custodianId) { this.custodianId = custodianId; }

    public String getStatus() { return status != null ? status : "ACTIVE"; }
    public void setStatus(String status) { this.status = status; }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(getStatus());
    }
}
