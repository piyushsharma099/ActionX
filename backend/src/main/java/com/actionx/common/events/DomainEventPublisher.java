package com.actionx.common.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class DomainEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(DomainEventPublisher.class);
    private final List<EventEnvelope> inMemoryOutbox = Collections.synchronizedList(new ArrayList<>());
    private final OutboxEventRepository outboxRepo;
    private final ObjectMapper objectMapper;

    @Autowired(required = false)
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${actionx.integrations.kafka-enabled:false}")
    private boolean kafkaEnabled;

    public DomainEventPublisher(OutboxEventRepository outboxRepo, ObjectMapper objectMapper) {
        this.outboxRepo = outboxRepo;
        this.objectMapper = objectMapper;
    }

    public void publish(EventEnvelope envelope) {
        if (envelope != null) {
            publish(envelope.eventType(), envelope);
        }
    }

    public void publish(String topic, EventEnvelope envelope) {
        inMemoryOutbox.add(envelope);
        log.info("domain_event topic={} type={} correlationId={}", topic, envelope.eventType(), envelope.correlationId());
        try {
            String json = objectMapper.writeValueAsString(envelope);
            OutboxEvent event = new OutboxEvent(envelope.eventType(), topic, envelope.correlationId(), json);
            if (kafkaEnabled && kafkaTemplate != null) {
                kafkaTemplate.send(topic, envelope.correlationId(), json);
                event.markPublished();
            }
            outboxRepo.save(event);
        } catch (Exception e) {
            log.warn("Failed to persist/publish outbox event: {}", e.getMessage());
        }
    }

    public List<EventEnvelope> recentEvents() {
        synchronized (inMemoryOutbox) {
            return inMemoryOutbox.stream().skip(Math.max(0, inMemoryOutbox.size() - 50)).toList();
        }
    }
}
