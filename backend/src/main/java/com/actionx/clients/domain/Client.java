package com.actionx.clients.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "clients")
public class Client extends BaseEntity {

    @Column(name = "client_id", nullable = false, unique = true, length = 120)
    private String clientId;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "client_type", nullable = false, length = 80)
    private String clientType;

    @Column(name = "bic", length = 32)
    private String bic;

    @Column(name = "lei", length = 64)
    private String lei;

    @Column(name = "country", nullable = false, length = 32)
    private String country;

    @Column(name = "base_currency", nullable = false, length = 8)
    private String baseCurrency = "USD";

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";

    @Column(name = "contact_information", columnDefinition = "TEXT")
    private String contactInformation;

    protected Client() {}

    public Client(String clientId, String name, String clientType, String bic, String lei, String country, String baseCurrency, String status, String contactInformation) {
        this.clientId = clientId;
        this.name = name;
        this.clientType = clientType;
        this.bic = bic;
        this.lei = lei;
        this.country = country != null ? country : "US";
        this.baseCurrency = baseCurrency != null ? baseCurrency : "USD";
        this.status = status != null ? status : "ACTIVE";
        this.contactInformation = contactInformation;
    }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getClientType() { return clientType; }
    public void setClientType(String clientType) { this.clientType = clientType; }

    public String getBic() { return bic; }
    public void setBic(String bic) { this.bic = bic; }

    public String getLei() { return lei; }
    public void setLei(String lei) { this.lei = lei; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getBaseCurrency() { return baseCurrency != null ? baseCurrency : "USD"; }
    public void setBaseCurrency(String baseCurrency) { this.baseCurrency = baseCurrency; }

    public String getStatus() { return status != null ? status : "ACTIVE"; }
    public void setStatus(String status) { this.status = status; }

    public String getContactInformation() { return contactInformation; }
    public void setContactInformation(String contactInformation) { this.contactInformation = contactInformation; }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(getStatus());
    }
}
