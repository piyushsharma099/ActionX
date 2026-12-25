package com.actionx.ai.rag;

import java.time.LocalDateTime;

/**
 * Domain entity representing a chunked section of the ActionX Knowledge Base.
 * Used for vector embedding retrieval and RAG context construction.
 */
public class DocumentChunk {
    private String id;
    private String sectionTitle;
    private String content;
    private String sourceFile;
    private LocalDateTime indexedAt;

    public DocumentChunk(String id, String sectionTitle, String content, String sourceFile) {
        this.id = id;
        this.sectionTitle = sectionTitle;
        this.content = content;
        this.sourceFile = sourceFile;
        this.indexedAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getSectionTitle() { return sectionTitle; }
    public String getContent() { return content; }
    public String getSourceFile() { return sourceFile; }
    public LocalDateTime getIndexedAt() { return indexedAt; }
}
