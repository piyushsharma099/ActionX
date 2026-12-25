package com.actionx.messages.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "event_message_links")
public class EventMessageLink extends BaseEntity {

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "message_id", nullable = false)
    private UUID messageId;

    @Column(name = "link_type", nullable = false)
    private String linkType;

    protected EventMessageLink() {}

    public EventMessageLink(UUID eventId, UUID messageId, String linkType) {
        this.eventId = eventId;
        this.messageId = messageId;
        this.linkType = linkType;
    }

    public UUID getEventId() { return eventId; }
    public UUID getMessageId() { return messageId; }
    public String getLinkType() { return linkType; }
}
