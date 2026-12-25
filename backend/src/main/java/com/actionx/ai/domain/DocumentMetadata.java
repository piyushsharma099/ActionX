package com.actionx.ai.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "document_metadata")
public class DocumentMetadata extends BaseEntity {
    @Column(nullable = false)
    private String templateName;
    private String documentType;
    private String versionLabel;
    private String storageBucket;
    private String storagePath;
    private String uploadedBy;
    private Instant uploadedAt;
    private String status;

    protected DocumentMetadata() {}

    public DocumentMetadata(String templateName, String documentType, String versionLabel, String storageBucket, String storagePath, String uploadedBy) {
        this.templateName = templateName;
        this.documentType = documentType;
        this.versionLabel = versionLabel;
        this.storageBucket = storageBucket;
        this.storagePath = storagePath;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = Instant.now();
        this.status = "PROCESSED";
    }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }
    public String getVersionLabel() { return versionLabel; }
    public void setVersionLabel(String versionLabel) { this.versionLabel = versionLabel; }
    public String getStorageBucket() { return storageBucket; }
    public void setStorageBucket(String storageBucket) { this.storageBucket = storageBucket; }
    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public Instant getUploadedAt() { return uploadedAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
