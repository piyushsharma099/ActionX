package com.actionx.audit.repository;

import com.actionx.audit.domain.AuditRecord;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepository extends JpaRepository<AuditRecord, UUID> {
    List<AuditRecord> findTop50ByEntityTypeAndEntityIdOrderByOccurredAtDesc(String entityType, String entityId);
    List<AuditRecord> findTop50ByEntityIdOrderByOccurredAtDesc(String entityId);
    List<AuditRecord> findTop50ByOrderByOccurredAtDesc();
}
