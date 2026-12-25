package com.actionx.ai.repository;

import com.actionx.ai.domain.AiOutput;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AiOutputRepository extends JpaRepository<AiOutput, UUID> {
    Optional<AiOutput> findByRequestId(UUID requestId);
}
