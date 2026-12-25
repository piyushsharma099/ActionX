package com.actionx.reconciliation.repository;

import com.actionx.reconciliation.domain.BreakStatus;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationBreakRepository extends JpaRepository<ReconciliationBreak, UUID> {
    List<ReconciliationBreak> findByEventId(UUID eventId);
    long countByStatusNot(BreakStatus status);
}
