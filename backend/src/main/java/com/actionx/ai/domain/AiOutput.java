package com.actionx.ai.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "ai_outputs")
public class AiOutput extends BaseEntity {
    private UUID requestId;
    @Column(columnDefinition = "TEXT")
    private String outputText;
    @Column(columnDefinition = "TEXT")
    private String approvedOutput;

    protected AiOutput() {}

    public AiOutput(UUID requestId, String outputText) {
        this.requestId = requestId;
        this.outputText = outputText;
    }

    public UUID getRequestId() { return requestId; }
    public String getOutputText() { return outputText; }
    public String getApprovedOutput() { return approvedOutput; }

    public void approve(String text) { this.approvedOutput = text; }
}
