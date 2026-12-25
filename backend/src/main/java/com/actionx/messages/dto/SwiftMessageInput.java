package com.actionx.messages.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public class SwiftMessageInput {
    private String messageRef;
    private String messageType;
    private String source;
    private String format;

    @NotBlank
    private String rawMessage;

    public SwiftMessageInput() {}

    public SwiftMessageInput(String rawMessage) {
        this.rawMessage = rawMessage;
        this.source = "Manual Upload";
        this.format = "SWIFT";
    }

    public SwiftMessageInput(String messageRef, String messageType, String rawMessage) {
        this.messageRef = messageRef;
        this.messageType = messageType;
        this.rawMessage = rawMessage;
        this.source = "Manual Upload";
        this.format = "SWIFT";
    }

    public SwiftMessageInput(String messageRef, String messageType, String rawMessage, String source, String format) {
        this.messageRef = messageRef;
        this.messageType = messageType;
        this.rawMessage = rawMessage;
        this.source = source != null ? source : "Manual Upload";
        this.format = format != null ? format : "SWIFT";
    }

    public String messageRef() { return messageRef; }
    public String getMessageRef() { return messageRef; }
    public void setMessageRef(String messageRef) { this.messageRef = messageRef; }

    public String messageType() { return messageType; }
    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }

    public String source() { return source; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String format() { return format; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public String rawMessage() { return rawMessage; }
    public String getRawMessage() { return rawMessage; }
    public void setRawMessage(String rawMessage) { this.rawMessage = rawMessage; }
}
