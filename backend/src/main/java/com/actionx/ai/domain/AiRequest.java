package com.actionx.ai.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "ai_requests")
public class AiRequest extends BaseEntity {
    @Column(nullable = false)
    private String feature;
    private String username;
    private String eventRef;
    private String model;
    private String status;
    private Boolean approved = false;

    protected AiRequest() {}

    public AiRequest(String feature, String username, String eventRef, String model, String status) {
        this.feature = feature;
        this.username = username;
        this.eventRef = eventRef;
        this.model = model;
        this.status = status;
    }

    public String getFeature() { return feature; }
    public String getUsername() { return username; }
    public String getEventRef() { return eventRef; }
    public String getModel() { return model; }
    public String getStatus() { return status; }
    public Boolean getApproved() { return approved; }

    public void approve() { this.approved = true; this.status = "APPROVED"; }
}
