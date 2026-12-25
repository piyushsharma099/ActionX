package com.actionx.notifications.repository;

import com.actionx.notifications.domain.EventNotificationTemplate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EventNotificationTemplateRepository extends JpaRepository<EventNotificationTemplate, UUID> {
    Optional<EventNotificationTemplate> findByEventIdAndStatus(UUID eventId, String status);
    List<EventNotificationTemplate> findByEventIdOrderByAttachedAtDesc(UUID eventId);
}
