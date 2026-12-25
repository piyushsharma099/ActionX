package com.actionx.audit.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "audit_records")
public class AuditRecord extends BaseEntity {
    private String entityType;
    private String entityId;
    private String action;
    private String username;
    private Instant occurredAt;
    @Column(columnDefinition = "TEXT")
    private String oldValue;
    @Column(columnDefinition = "TEXT")
    private String newValue;
    private String reason;
    private String correlationId;
    private String source;

    protected AuditRecord() {}

    public AuditRecord(String entityType, String entityId, String action, String username, String oldValue,
                       String newValue, String reason, String correlationId, String source) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.username = username;
        this.occurredAt = Instant.now();
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.reason = reason;
        this.correlationId = correlationId;
        this.source = source;
    }

    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getAction() { return action; }
    public String getUsername() { return username; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getOldValue() { return oldValue; }
    public String getNewValue() { return newValue; }
    public String getReason() { return reason; }
    public String getCorrelationId() { return correlationId; }
    public String getSource() { return source; }
}
