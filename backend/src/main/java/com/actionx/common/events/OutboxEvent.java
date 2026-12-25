package com.actionx.common.events;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * TRANSACTIONAL OUTBOX PATTERN ENTITY
 * 
 * DESIGN RATIONALE:
 * Direct network publishing to Kafka within an active database transaction creates a dual-write vulnerability.
 * If the database transaction succeeds but Kafka fails (or vice versa), the system loses event consistency.
 * 
 * SOLUTION:
 * The OutboxEvent entity is written to the 'outbox_events' table in the SAME database transaction
 * as the core business mutation (e.g. creating an Event, updating a Position, or generating an Entitlement).
 * A separate background publisher polls PENDING outbox records and safely dispatches them to Kafka with retries.
 */
@Entity
@Table(name = "outbox_events")
public class OutboxEvent {

    @Id
    private UUID id;

    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "aggregate_type", length = 80)
    private String aggregateType;

    @Column(name = "aggregate_id", length = 120)
    private String aggregateId;

    @Column(name = "event_type", nullable = false, length = 120)
    private String eventType;

    @Column(name = "topic")
    private String topic;

    @Column(name = "correlation_id", length = 120)
    private String correlationId;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "PENDING"; // PENDING, PUBLISHED, FAILED

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    protected OutboxEvent() {}

    public OutboxEvent(String eventType, String topic, String correlationId, String payload) {
        this(UUID.randomUUID(), "BUSINESS", correlationId, eventType, topic, correlationId, payload);
    }

    public OutboxEvent(UUID eventId, String aggregateType, String aggregateId, String eventType, String topic, String correlationId, String payload) {
        this.id = UUID.randomUUID();
        this.eventId = eventId != null ? eventId : UUID.randomUUID();
        this.aggregateType = aggregateType != null ? aggregateType : "BUSINESS";
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.topic = topic != null ? topic : eventType;
        this.correlationId = correlationId;
        this.payload = payload;
        this.status = "PENDING";
        this.retryCount = 0;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getAggregateType() { return aggregateType; }
    public String getAggregateId() { return aggregateId; }
    public String getEventType() { return eventType; }
    public String getTopic() { return topic; }
    public String getCorrelationId() { return correlationId; }
    public String getPayload() { return payload; }
    public String getPayloadJson() { return payload; }
    public String getStatus() { return status; }
    public int getRetryCount() { return retryCount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public String getLastError() { return lastError; }

    public void markPublished() {
        this.status = "PUBLISHED";
        this.publishedAt = Instant.now();
    }

    public void markFailed(String errorReason) {
        this.retryCount++;
        this.lastError = errorReason;
        if (this.retryCount >= 5) {
            this.status = "FAILED";
        } else {
            this.status = "PENDING";
        }
    }
}
