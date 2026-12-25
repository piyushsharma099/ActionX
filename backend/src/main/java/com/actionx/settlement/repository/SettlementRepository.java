package com.actionx.settlement.repository;

import com.actionx.settlement.domain.Settlement;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettlementRepository extends JpaRepository<Settlement, UUID> {
    List<Settlement> findByEventId(UUID eventId);
}
