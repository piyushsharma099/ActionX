package com.actionx.clients.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "parties")
public class Party extends BaseEntity {

    @Column(name = "bic", length = 32)
    private String bic;

    @Column(name = "lei", length = 64)
    private String lei;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "country", nullable = false, length = 32)
    private String country;

    @Column(name = "party_type", nullable = false, length = 80)
    private String partyType;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";

    protected Party() {}

    public Party(String bic, String lei, String name, String country, String partyType, String status) {
        this.bic = bic;
        this.lei = lei;
        this.name = name;
        this.country = country != null ? country : "US";
        this.partyType = partyType;
        this.status = status != null ? status : "ACTIVE";
    }

    public String getBic() { return bic; }
    public void setBic(String bic) { this.bic = bic; }

    public String getLei() { return lei; }
    public void setLei(String lei) { this.lei = lei; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getPartyType() { return partyType; }
    public void setPartyType(String partyType) { this.partyType = partyType; }

    public String getStatus() { return status != null ? status : "ACTIVE"; }
    public void setStatus(String status) { this.status = status; }
}
