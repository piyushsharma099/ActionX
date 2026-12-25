package com.actionx.notifications.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Entity establishing the association between a Corporate Action Event and a Notification Template.
 * Enforces version-locking so attached template versions remain immutable for historical audit trailing.
 */
@Entity
@Table(name = "event_notification_templates")
public class EventNotificationTemplate extends BaseEntity {
    @Column(nullable = false)
    private UUID eventId;

    @Column(nullable = false)
    private UUID templateId;

    private String attachedBy;
    private Instant attachedAt;

    @Column(nullable = false)
    private String templateVersion;

    @Column(nullable = false)
    private String status;

    protected EventNotificationTemplate() {}

    public EventNotificationTemplate(UUID eventId, UUID templateId, String templateVersion, String attachedBy) {
        this.eventId = eventId;
        this.templateId = templateId;
        this.templateVersion = templateVersion;
        this.attachedBy = attachedBy;
        this.attachedAt = Instant.now();
        this.status = "ACTIVE";
    }

    public UUID getEventId() { return eventId; }
    public UUID getTemplateId() { return templateId; }
    public String getAttachedBy() { return attachedBy; }
    public Instant getAttachedAt() { return attachedAt; }
    public String getTemplateVersion() { return templateVersion; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
