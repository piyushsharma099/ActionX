package com.actionx.entitlements.repository;

import com.actionx.entitlements.domain.Entitlement;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntitlementRepository extends JpaRepository<Entitlement, UUID> {
    List<Entitlement> findByEventId(UUID eventId);
}
