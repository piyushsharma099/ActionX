package com.actionx.ai.repository;

import com.actionx.ai.domain.AiRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AiRequestRepository extends JpaRepository<AiRequest, UUID> {
    List<AiRequest> findAllByOrderByCreatedAtDesc();
}
