package com.actionx.messages.repository;

import com.actionx.messages.domain.MessageType;
import com.actionx.messages.domain.ProcessingStatus;
import com.actionx.messages.domain.SwiftMessage;
import com.actionx.messages.domain.ValidationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SwiftMessageRepository extends JpaRepository<SwiftMessage, UUID>, JpaSpecificationExecutor<SwiftMessage> {
    Optional<SwiftMessage> findByMessageRef(String messageRef);
    boolean existsByMessageRef(String messageRef);
    long countByProcessingStatus(ProcessingStatus status);
    List<SwiftMessage> findByMessageType(MessageType type);
    List<SwiftMessage> findByEventRef(String eventRef);
    List<SwiftMessage> findByEventRefOrderByCreatedAtDesc(String eventRef);
    Optional<SwiftMessage> findFirstByEventRefAndMessageTypeAndProcessingStatus(String eventRef, MessageType messageType, ProcessingStatus status);
    Optional<SwiftMessage> findFirstByEventRefAndMessageTypeAndValidationStatus(String eventRef, MessageType messageType, ValidationStatus status);
    Optional<SwiftMessage> findBySeme(String seme);
}
