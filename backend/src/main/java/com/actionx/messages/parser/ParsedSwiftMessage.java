package com.actionx.messages.parser;

import com.actionx.messages.domain.MessageType;
import java.util.Map;

public record ParsedSwiftMessage(
    MessageType type,
    String messageRef,
    String eventRef,
    String sender,
    String receiver,
    String swiftReference,
    String seme,
    String corpRef,
    Map<String, String> fields
) {}
