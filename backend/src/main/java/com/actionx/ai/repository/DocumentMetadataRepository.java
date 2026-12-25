package com.actionx.ai.repository;

import com.actionx.ai.domain.DocumentChunk;
import com.actionx.ai.domain.DocumentMetadata;
import com.actionx.ai.domain.AiRequest;
import com.actionx.ai.domain.AiOutput;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentMetadataRepository extends JpaRepository<DocumentMetadata, UUID> {
    List<DocumentMetadata> findAllByOrderByUploadedAtDesc();
}
