package com.actionx.ai.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "document_chunks")
public class DocumentChunk extends BaseEntity {
    @Column(nullable = false)
    private UUID documentId;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String chunkText;
    private Integer pageNumber;
    @Column(columnDefinition = "TEXT")
    private String metadataJson;

    protected DocumentChunk() {}

    public DocumentChunk(UUID documentId, String chunkText, Integer pageNumber, String metadataJson) {
        this.documentId = documentId;
        this.chunkText = chunkText;
        this.pageNumber = pageNumber;
        this.metadataJson = metadataJson;
    }

    public UUID getDocumentId() { return documentId; }
    public String getChunkText() { return chunkText; }
    public Integer getPageNumber() { return pageNumber; }
    public String getMetadataJson() { return metadataJson; }
}
