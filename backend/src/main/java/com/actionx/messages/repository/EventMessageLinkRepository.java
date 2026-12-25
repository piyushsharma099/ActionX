package com.actionx.messages.repository;

import com.actionx.messages.domain.EventMessageLink;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventMessageLinkRepository extends JpaRepository<EventMessageLink, UUID> {
    boolean existsByEventIdAndLinkType(UUID eventId, String linkType);
    List<EventMessageLink> findByEventId(UUID eventId);
    List<EventMessageLink> findByMessageId(UUID messageId);
    Optional<EventMessageLink> findFirstByEventIdAndLinkType(UUID eventId, String linkType);
}
