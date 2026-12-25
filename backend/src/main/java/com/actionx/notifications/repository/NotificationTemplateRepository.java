package com.actionx.notifications.repository;

import com.actionx.notifications.domain.NotificationTemplate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, UUID> {
    List<NotificationTemplate> findByStatusOrderByCreatedAtDesc(String status);
    Optional<NotificationTemplate> findByTemplateName(String templateName);
    void deleteByTemplateName(String templateName);
}
