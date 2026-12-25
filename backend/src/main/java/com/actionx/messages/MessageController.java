package com.actionx.messages;

import com.actionx.messages.domain.MessageType;
import com.actionx.messages.domain.ProcessingStatus;
import com.actionx.messages.domain.SwiftMessage;
import com.actionx.messages.domain.ValidationStatus;
import com.actionx.messages.dto.SwiftMessageInput;
import com.actionx.messages.repository.SwiftMessageRepository;
import com.actionx.messages.service.MessageService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/messages")
public class MessageController {
    private final MessageService messageService;
    private final SwiftMessageRepository messages;

    public MessageController(MessageService messageService, SwiftMessageRepository messages) {
        this.messageService = messageService;
        this.messages = messages;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MESSAGE_PROCESS') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR')")
    public SwiftMessage ingest(@Valid @RequestBody SwiftMessageInput input) {
        return messageService.ingest(input);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MESSAGE_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public Page<SwiftMessage> search(
            @RequestParam(required = false) MessageType type,
            @RequestParam(required = false) ProcessingStatus status,
            @RequestParam(required = false) ValidationStatus validationStatus,
            @RequestParam(required = false) String eventRef,
            @RequestParam(required = false) String seme,
            @RequestParam(required = false) String corpRef,
            @RequestParam(required = false) String isin,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String format,
            @RequestParam(required = false) String query,
            Pageable pageable) {

        Specification<SwiftMessage> spec = Specification.where(null);

        if (type != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("messageType"), type));
        }
        if (status != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("processingStatus"), status));
        }
        if (validationStatus != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("validationStatus"), validationStatus));
        }
        if (eventRef != null && !eventRef.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("eventRef"), eventRef));
        }
        if (seme != null && !seme.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("seme")), "%" + seme.toLowerCase() + "%"));
        }
        if (corpRef != null && !corpRef.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("corpRef")), "%" + corpRef.toLowerCase() + "%"));
        }
        if (isin != null && !isin.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("isin"), isin));
        }
        if (source != null && !source.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("source"), source));
        }
        if (format != null && !format.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("format"), format));
        }
        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.toLowerCase() + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("messageRef")), pattern),
                    cb.like(cb.lower(root.get("eventRef")), pattern),
                    cb.like(cb.lower(root.get("seme")), pattern),
                    cb.like(cb.lower(root.get("isin")), pattern)
            ));
        }

        return messages.findAll(spec, pageable);
    }

    @GetMapping("/event/{eventRef}")
    @PreAuthorize("hasAuthority('MESSAGE_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public List<SwiftMessage> getEventMessages(@PathVariable String eventRef) {
        return messages.findByEventRefOrderByCreatedAtDesc(eventRef);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('MESSAGE_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public SwiftMessage detail(@PathVariable UUID id) {
        return messages.findById(id).orElseThrow();
    }
}
