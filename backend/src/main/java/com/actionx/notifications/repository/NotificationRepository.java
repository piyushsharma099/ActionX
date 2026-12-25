package com.actionx.notifications.repository;

import com.actionx.notifications.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByEventIdOrderByCreatedAtDesc(UUID eventId);
}
