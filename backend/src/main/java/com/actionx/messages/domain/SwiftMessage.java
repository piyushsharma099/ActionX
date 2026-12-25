package com.actionx.messages.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "swift_messages")
public class SwiftMessage extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String messageRef;
    private String eventRef;
    @Enumerated(EnumType.STRING)
    private MessageType messageType;
    private String sender;
    private String receiver;
    @Enumerated(EnumType.STRING)
    private ProcessingStatus processingStatus;
    @Enumerated(EnumType.STRING)
    private ValidationStatus validationStatus;
    private Instant messageDate;
    private String swiftReference;
    private String correlationId;
    @Column(columnDefinition = "TEXT")
    private String rawMessage;
    @Column(columnDefinition = "TEXT")
    private String validationErrors;

    private String source;
    private String format;
    private String seme;
    private String corpRef;
    private String isin;
    private String securityId;
    private String originalMessageId;
    private String originalSeme;

    protected SwiftMessage() {}

    public SwiftMessage(String messageRef, MessageType messageType, String rawMessage, String correlationId) {
        this(messageRef, messageType, rawMessage, correlationId, "Manual Upload", "SWIFT");
    }

    public SwiftMessage(String messageRef, MessageType messageType, String rawMessage, String correlationId, String source, String format) {
        this.messageRef = messageRef;
        this.messageType = messageType;
        this.rawMessage = rawMessage;
        this.correlationId = correlationId;
        this.source = source != null ? source : "Manual Upload";
        this.format = format != null ? format : "SWIFT";
        this.processingStatus = ProcessingStatus.RECEIVED;
        this.validationStatus = ValidationStatus.PENDING;
        this.messageDate = Instant.now();
    }

    public String getMessageRef() { return messageRef; }
    public String getEventRef() { return eventRef; }
    public MessageType getMessageType() { return messageType; }
    public String getSender() { return sender; }
    public String getReceiver() { return receiver; }
    public ProcessingStatus getProcessingStatus() { return processingStatus; }
    public ValidationStatus getValidationStatus() { return validationStatus; }
    public Instant getMessageDate() { return messageDate; }
    public String getSwiftReference() { return swiftReference; }
    public String getCorrelationId() { return correlationId; }
    public String getRawMessage() { return rawMessage; }
    public String getValidationErrors() { return validationErrors; }
    public String getSource() { return source; }
    public String getFormat() { return format; }
    public String getSeme() { return seme; }
    public String getCorpRef() { return corpRef; }
    public String getIsin() { return isin; }
    public String getSecurityId() { return securityId; }
    public String getOriginalMessageId() { return originalMessageId; }
    public String getOriginalSeme() { return originalSeme; }

    public void setSeme(String seme) { this.seme = seme; }
    public void setCorpRef(String corpRef) { this.corpRef = corpRef; }
    public void setIsin(String isin) { this.isin = isin; }
    public void setSecurityId(String securityId) { this.securityId = securityId; }
    public void setSender(String sender) { this.sender = sender; }
    public void setReceiver(String receiver) { this.receiver = receiver; }
    public void setEventRef(String eventRef) { this.eventRef = eventRef; }
    public void setSource(String source) { this.source = source; }
    public void setFormat(String format) { this.format = format; }

    public void parsed(String eventRef, String sender, String receiver, String swiftReference) {
        this.eventRef = eventRef;
        this.sender = sender;
        this.receiver = receiver;
        this.swiftReference = swiftReference;
        this.processingStatus = ProcessingStatus.BUSINESS_VALIDATED;
        this.validationStatus = ValidationStatus.VALID;
    }

    public void fail(String errors) {
        this.processingStatus = ProcessingStatus.FAILED;
        this.validationStatus = ValidationStatus.INVALID;
        this.validationErrors = errors;
    }

    public void failParsing(String errors) {
        this.processingStatus = ProcessingStatus.PARSING_FAILED;
        this.validationStatus = ValidationStatus.PARSING_FAILED;
        this.validationErrors = errors;
    }

    public void failSecurityValidation(String errors) {
        this.processingStatus = ProcessingStatus.SECURITY_VALIDATION_FAILED;
        this.validationStatus = ValidationStatus.SECURITY_VALIDATION_FAILED;
        this.validationErrors = errors;
    }

    public void markDuplicate(String originalMsgId, String originalSemeRef, String reason) {
        this.processingStatus = ProcessingStatus.FAILED;
        this.validationStatus = ValidationStatus.DUPLICATE_MESSAGE;
        this.originalMessageId = originalMsgId;
        this.originalSeme = originalSemeRef;
        this.validationErrors = reason;
    }

    public void markAccepted() {
        this.processingStatus = ProcessingStatus.ACCEPTED;
        this.validationStatus = ValidationStatus.ACCEPTED;
    }

    public void processed() { 
        this.processingStatus = ProcessingStatus.PROCESSED;
        if (this.validationStatus == ValidationStatus.PENDING || this.validationStatus == ValidationStatus.VALID) {
            this.validationStatus = ValidationStatus.ACCEPTED;
        }
    }
}
