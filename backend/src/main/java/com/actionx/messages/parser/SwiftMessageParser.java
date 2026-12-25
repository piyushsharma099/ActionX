package com.actionx.messages.parser;

import com.actionx.common.api.BusinessException;
import com.actionx.messages.domain.MessageType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Robust ISO 15022 SWIFT MT Message Parser.
 * Handles both full SWIFT envelope messages ({1:..}{2:..}{4:..}) and raw FIN field payloads.
 */
@Component
public class SwiftMessageParser {
    private static final Pattern TYPE = Pattern.compile("(?i)(?:\\{2:[IO])?MT?(\\d{3})");
    private static final Pattern FIELD = Pattern.compile(":(\\d{2}[A-Z]?)::?([A-Z0-9]{4})?/?/?([^\\r\\n]+)");

    public ParsedSwiftMessage parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw invalid("SWIFT raw message content cannot be blank.");
        }

        MessageType type = messageType(raw);
        Map<String, String> fields = fields(raw);
        String eventRef = first(fields, "20C:CORP", "20C");
        if (eventRef == null || eventRef.isBlank()) {
            throw invalid("Missing mandatory field :20C::CORP. Corporate Action Event reference is required.");
        }
        String seme = first(fields, "20C:SEME");
        String corpRef = eventRef;
        
        String messageRef = seme;
        if (messageRef == null || messageRef.isBlank()) {
            messageRef = type + "-" + UUID.nameUUIDFromBytes(raw.getBytes());
        }
        String sender = raw.contains("{1:") && raw.length() >= 18 ? raw.substring(6, Math.min(18, raw.length())).replace("}", "") : "BANKUS33AXXX";
        String receiver = raw.contains("{2:I") ? raw.substring(raw.indexOf("{2:I") + 4, Math.min(raw.indexOf("{2:I") + 16, raw.length())) : "CUSTUS33XXXX";

        return new ParsedSwiftMessage(type, messageRef, eventRef, sender, receiver, eventRef, seme, corpRef, fields);
    }

    private MessageType messageType(String raw) {
        Matcher matcher = TYPE.matcher(raw);
        if (matcher.find()) {
            return MessageType.valueOf("MT" + matcher.group(1));
        }
        if (raw.contains("DIVI") || raw.contains("CAEV") || raw.contains("CORP")) {
            return MessageType.MT564;
        }
        return MessageType.MT564;
    }

    private Map<String, String> fields(String raw) {
        Map<String, String> parsed = new HashMap<>();
        Matcher matcher = FIELD.matcher(raw);
        while (matcher.find()) {
            String tag = matcher.group(1);
            String qualifier = matcher.group(2);
            String value = matcher.group(3).trim();
            parsed.put(qualifier == null ? tag : tag + ":" + qualifier, value);
        }
        return parsed;
    }

    private String first(Map<String, String> fields, String... keys) {
        for (String key : keys) {
            if (fields.containsKey(key)) return fields.get(key);
        }
        return null;
    }

    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_MESSAGE", message);
    }
}
