package com.actionx.messages.domain;

public enum ValidationStatus {
    PENDING,
    VALID,
    INVALID,
    ACCEPTED,
    DUPLICATE_MESSAGE,
    SECURITY_VALIDATION_FAILED,
    PARSING_FAILED
}
