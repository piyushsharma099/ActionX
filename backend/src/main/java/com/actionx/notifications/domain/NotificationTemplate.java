package com.actionx.notifications.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_templates")
public class NotificationTemplate extends BaseEntity {
    @Column(nullable = false)
    private String templateName;
    @Column(nullable = false)
    private String templateVersion;
    private String documentType;
    private String storagePath;
    private String status;
    private String uploadedBy;

    protected NotificationTemplate() {}

    public NotificationTemplate(String templateName, String templateVersion, String documentType, String storagePath, String uploadedBy) {
        this.templateName = templateName;
        this.templateVersion = templateVersion;
        this.documentType = documentType;
        this.storagePath = storagePath;
        this.uploadedBy = uploadedBy;
        this.status = "ACTIVE";
    }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public String getTemplateVersion() { return templateVersion; }
    public void setTemplateVersion(String templateVersion) { this.templateVersion = templateVersion; }
    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }
    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }
    public String getStatus() { return status; }
    public void updateStatus(String status) { this.status = status; }
    public String getUploadedBy() { return uploadedBy; }
}
