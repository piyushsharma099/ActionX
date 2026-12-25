package com.actionx.notifications.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {
    @Column(nullable = false)
    private UUID eventId;
    private UUID templateId;
    private String templateName;
    private String templateVersion;
    private String status;
    @Column(columnDefinition = "TEXT")
    private String generatedContent;
    private String createdBy;
    private String approvedBy;
    private Instant approvedAt;

    protected Notification() {}

    public Notification(UUID eventId, UUID templateId, String templateName, String templateVersion, String generatedContent, String createdBy) {
        this.eventId = eventId;
        this.templateId = templateId;
        this.templateName = templateName;
        this.templateVersion = templateVersion;
        this.generatedContent = generatedContent;
        this.createdBy = createdBy;
        this.status = "DRAFT";
    }

    public UUID getEventId() { return eventId; }
    public UUID getTemplateId() { return templateId; }
    public String getTemplateName() { return templateName; }
    public String getTemplateVersion() { return templateVersion; }
    public String getStatus() { return status; }
    public String getGeneratedContent() { return generatedContent; }
    public String getCreatedBy() { return createdBy; }
    public String getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }

    public void updateContent(String content) { this.generatedContent = content; }
    public void approve(String approvedBy) {
        this.status = "APPROVED";
        this.approvedBy = approvedBy;
        this.approvedAt = Instant.now();
    }
}
