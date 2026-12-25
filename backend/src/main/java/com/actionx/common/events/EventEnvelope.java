package com.actionx.common.events;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record EventEnvelope(
        UUID eventId,
        String eventType,
        Instant timestamp,
        String correlationId,
        String source,
        int version,
        Map<String, Object> payload
) {
    public static EventEnvelope of(String eventType, String correlationId, String source, Map<String, Object> payload) {
        return new EventEnvelope(UUID.randomUUID(), eventType, Instant.now(), correlationId, source, 1, payload);
    }
}
