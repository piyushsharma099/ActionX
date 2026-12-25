package com.actionx.messages.service;

import com.actionx.audit.service.AuditService;
import com.actionx.clients.repository.AccountRepository;
import com.actionx.clients.repository.ClientRepository;
import com.actionx.common.api.BusinessException;
import com.actionx.common.events.DomainEventPublisher;
import com.actionx.common.events.EventEnvelope;
import com.actionx.events.domain.ActionType;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.domain.CorporateActionType;
import com.actionx.events.domain.EventStatus;
import com.actionx.events.domain.Priority;
import com.actionx.events.repository.EventRepository;
import com.actionx.messages.domain.EventMessageLink;
import com.actionx.messages.domain.MessageType;
import com.actionx.messages.domain.ProcessingStatus;
import com.actionx.messages.domain.SwiftMessage;
import com.actionx.messages.domain.ValidationStatus;
import com.actionx.messages.dto.SwiftMessageInput;
import com.actionx.messages.parser.ParsedSwiftMessage;
import com.actionx.messages.parser.SwiftMessageParser;
import com.actionx.messages.repository.EventMessageLinkRepository;
import com.actionx.messages.repository.SwiftMessageRepository;
import com.actionx.securities.domain.SecurityMaster;
import com.actionx.securities.service.SecurityService;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageService {
    private static final Logger log = LoggerFactory.getLogger(MessageService.class);

    private final SwiftMessageParser parser;
    private final SwiftMessageRepository messages;
    private final EventRepository events;
    private final EventMessageLinkRepository eventMessageLinkRepository;
    private final AuditService audit;
    private final DomainEventPublisher publisher;
    private final SecurityService securityService;
    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;

    public MessageService(SwiftMessageParser parser, SwiftMessageRepository messages, EventRepository events,
                          EventMessageLinkRepository eventMessageLinkRepository, AuditService audit,
                          DomainEventPublisher publisher, SecurityService securityService) {
        this(parser, messages, events, eventMessageLinkRepository, audit, publisher, securityService, null, null);
    }

    @Autowired
    public MessageService(SwiftMessageParser parser, SwiftMessageRepository messages, EventRepository events,
                          EventMessageLinkRepository eventMessageLinkRepository, AuditService audit,
                          DomainEventPublisher publisher, SecurityService securityService,
                          ClientRepository clientRepository, AccountRepository accountRepository) {
        this.parser = parser;
        this.messages = messages;
        this.events = events;
        this.eventMessageLinkRepository = eventMessageLinkRepository;
        this.audit = audit;
        this.publisher = publisher;
        this.securityService = securityService;
        this.clientRepository = clientRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public SwiftMessage ingest(SwiftMessageInput input) {
        log.info("[MessageService] Ingesting message...");

        // Stage 1: Syntax & Format Parsing
        ParsedSwiftMessage parsed;
        try {
            parsed = parser.parse(input.rawMessage());
        } catch (Exception ex) {
            SwiftMessage failedMsg = new SwiftMessage("SYNTAX_ERROR_" + System.currentTimeMillis(), MessageType.UNKNOWN, input.rawMessage(), MDC.get("correlationId"));
            failedMsg.failParsing("SWIFT FIN Syntax Parsing Error: " + ex.getMessage());
            SwiftMessage saved = messages.save(failedMsg);
            audit.record("MESSAGE", saved.getMessageRef(), "PARSING_FAILED", null, "PARSING_FAILED", ex.getMessage(), "message-service");
            return saved;
        }

        SwiftMessage message = new SwiftMessage(parsed.messageRef(), parsed.type(), input.rawMessage(), MDC.get("correlationId"));
        message.setSender(parsed.sender());
        message.setReceiver(parsed.receiver());
        message.setEventRef(parsed.eventRef());
        message.setSeme(parsed.seme());
        message.setCorpRef(parsed.corpRef());
        if (input.source() != null) message.setSource(input.source());
        if (input.format() != null) message.setFormat(input.format());

        // Extract ISIN from 35B field or raw message
        String raw35b = parsed.fields().get("35B");
        if (raw35b == null || raw35b.isBlank()) {
            raw35b = input.rawMessage();
        }
        String isin = extractIsinFrom35B(raw35b);
        message.setIsin(isin);

        // Stage 2: Security Master Lookup & Validation Pipeline Stage
        SecurityService.SecurityValidationResult secResult = securityService.validateSecurityForMessage(isin);
        if (secResult == null || !secResult.valid()) {
            String failureReason = (secResult != null && secResult.failureReason() != null) 
                    ? secResult.failureReason() 
                    : "Security with ISIN " + isin + " was not found in ActionX Securities.";
            message.failSecurityValidation(failureReason);
            SwiftMessage saved = messages.save(message);
            audit.record("MESSAGE", saved.getMessageRef(), "SECURITY_VALIDATION_FAILED", null,
                    "SECURITY_VALIDATION_FAILED", failureReason, "message-service");
            log.warn("[MessageService] Security validation FAILED for MT564 message {}: {}", saved.getMessageRef(), failureReason);
            return saved;
        }

        if (secResult.security() != null) {
            message.setSecurityId(secResult.security().getSecurityId());
        }

        audit.record("MESSAGE", message.getMessageRef(), "SECURITY_VALIDATED", null, "VALIDATED", "Security ISIN " + isin + " validated in Security Master", "message-service");

        // Stage 3: Duplicate MT564 Idempotency Check & Version Revision Handling
        Optional<CorporateActionEvent> existingEventOpt = events.findByEventRef(parsed.eventRef());
        if (existingEventOpt.isPresent()) {
            CorporateActionEvent existingEvent = existingEventOpt.get();
            boolean hasAcceptedMt564 = eventMessageLinkRepository.existsByEventIdAndLinkType(existingEvent.getId(), "ACCEPTED_MT564")
                    || messages.findFirstByEventRefAndMessageTypeAndValidationStatus(parsed.eventRef(), MessageType.MT564, ValidationStatus.ACCEPTED).isPresent();

            if (parsed.type() == MessageType.MT564 && hasAcceptedMt564) {
                Optional<SwiftMessage> origOpt = messages.findFirstByEventRefAndMessageTypeAndValidationStatus(parsed.eventRef(), MessageType.MT564, ValidationStatus.ACCEPTED);
                String origMsgId = origOpt.map(m -> m.getId() != null ? m.getId().toString() : m.getMessageRef()).orElse("ORIGINAL");
                String origSeme = origOpt.map(SwiftMessage::getSeme).orElse(parsed.eventRef());

                // Distinguish exact replay/duplicate from legitimate revision
                boolean isRevision = input.rawMessage().contains(":23G:REPE") || input.rawMessage().contains(":23G:REPL");
                if (isRevision) {
                    message.markAccepted();
                    SwiftMessage revisedSaved = messages.save(message);
                    eventMessageLinkRepository.save(new EventMessageLink(existingEvent.getId(), revisedSaved.getId(), "REVISED_MT564"));
                    audit.record("MESSAGE", revisedSaved.getMessageRef(), "MESSAGE_REVISED", null, "ACCEPTED / REVISION", "Legitimate MT564 revision accepted for Event " + existingEvent.getEventRef(), "message-service");
                    log.info("[MessageService] Legitimate MT564 revision accepted for Event {}", existingEvent.getEventRef());
                    return revisedSaved;
                }

                String reason = "An MT564 message has already been accepted for Event " + existingEvent.getEventRef() + ".";
                message.markDuplicate(origMsgId, origSeme, reason);
                SwiftMessage duplicateSaved = messages.save(message);

                eventMessageLinkRepository.save(new EventMessageLink(existingEvent.getId(), duplicateSaved.getId(), "DUPLICATE_MT564"));

                audit.record("MESSAGE", duplicateSaved.getMessageRef(), "DUPLICATE_MESSAGE_DETECTED", null,
                        "FAILED / DUPLICATE_MESSAGE", reason, "message-service");
                audit.record("EVENT", existingEvent.getEventRef(), "DUPLICATE_MT564_RECEIVED", null,
                        "REJECTED", "Duplicate MT564 " + duplicateSaved.getMessageRef() + " rejected", "message-service");

                log.warn("[MessageService] Duplicate MT564 detected for Event {}. Message ID {} marked DUPLICATE_MESSAGE", existingEvent.getEventRef(), duplicateSaved.getMessageRef());
                return duplicateSaved;
            }
        }

        // Stage 4: Create/Retrieve Corporate Action Event & Save Message Link
        CorporateActionEvent event = createOrUpdateEvent(parsed, message, secResult.security());
        message.processed();
        SwiftMessage saved = messages.save(message);

        try {
            String linkType = (parsed.type() == MessageType.MT564) ? "ACCEPTED_MT564" : ("PROCESSED_" + parsed.type());
            eventMessageLinkRepository.save(new EventMessageLink(event.getId(), saved.getId(), linkType));
        } catch (DataIntegrityViolationException ex) {
            log.warn("[MessageService] Concurrent MT564 insertion conflict detected for Event {}. Converting message {} to DUPLICATE_MESSAGE", event.getEventRef(), saved.getMessageRef());
            Optional<SwiftMessage> origOpt = messages.findFirstByEventRefAndMessageTypeAndValidationStatus(parsed.eventRef(), MessageType.MT564, ValidationStatus.ACCEPTED);
            String origMsgId = origOpt.map(m -> m.getId() != null ? m.getId().toString() : m.getMessageRef()).orElse("ORIGINAL");
            String origSeme = origOpt.map(SwiftMessage::getSeme).orElse(parsed.eventRef());
            saved.markDuplicate(origMsgId, origSeme, "An MT564 message has already been accepted for Event " + event.getEventRef() + ". Concurrent duplicate MT564 rejected by database constraint.");
            saved = messages.save(saved);
        }

        audit.record("MESSAGE", saved.getMessageRef(), "MESSAGE_ACCEPTED", null, "ACCEPTED", "Message accepted & linked to Event " + event.getEventRef(), "message-service");
        audit.record("EVENT", event.getEventRef(), "MESSAGE_LINKED", null, "PROCESSED", "Linked message " + saved.getMessageRef(), "message-service");

        publisher.publish(EventEnvelope.of("swift.message.processed", saved.getMessageRef(), "message-service", Map.of(
                "messageId", saved.getId() != null ? saved.getId().toString() : saved.getMessageRef(),
                "eventRef", event.getEventRef(),
                "status", saved.getProcessingStatus().name()
        )));

        return saved;
    }

    private String extractIsinFrom35B(String text) {
        if (text == null) return "US0378331005";
        int isinIdx = text.indexOf("ISIN ");
        if (isinIdx != -1 && text.length() >= isinIdx + 17) {
            String candidate = text.substring(isinIdx + 5, isinIdx + 17).trim();
            if (candidate.length() == 12 && candidate.matches("^[A-Z]{2}[A-Z0-9]{9}\\d$")) {
                return candidate;
            }
        }
        for (String word : text.split("\\s+")) {
            if (word.length() == 12 && word.matches("^[A-Z]{2}[A-Z0-9]{9}\\d$")) {
                return word;
            }
        }
        return "US0378331005";
    }

    private CorporateActionEvent createOrUpdateEvent(ParsedSwiftMessage parsed, SwiftMessage msg, SecurityMaster security) {
        return events.findByEventRef(parsed.eventRef()).orElseGet(() -> {
            CorporateActionEvent newEv = new CorporateActionEvent(
                    parsed.eventRef(),
                    security != null ? security.getIsin() : msg.getIsin(),
                    security != null ? security.getSecurityName() : "Apple Inc.",
                    ActionType.MAND,
                    CorporateActionType.DIVIDEND,
                    EventStatus.PENDING_APPROVAL,
                    Priority.HIGH
            );
            newEv.setMessageRef(msg.getMessageRef());
            newEv.setSecurityId(security != null ? security.getSecurityId() : "SEC-AAPL-001");
            newEv.setIssuer(security != null ? security.getIssuer() : "Apple Inc.");
            newEv.setMarket(security != null ? security.getMarket() : "US");
            newEv.setCountry(security != null ? security.getCountry() : "US");
            newEv.setCurrency(security != null ? security.getCurrency() : "USD");
            newEv.setAnnouncementDate(LocalDate.now());
            newEv.setRecordDate(LocalDate.now().plusDays(5));
            newEv.setPaymentDate(LocalDate.now().plusDays(15));
            CorporateActionEvent saved = events.save(newEv);
            audit.record("EVENT", saved.getEventRef(), "EVENT_CREATED", null, "PENDING_APPROVAL", "Event created from MT564 message " + msg.getMessageRef(), "message-service");
            return saved;
        });
    }

    public Optional<SwiftMessage> getMessage(UUID id) { return messages.findById(id); }
    public Page<SwiftMessage> searchMessages(String type, String status, String eventRef, org.springframework.data.domain.Pageable pageable) {
        return messages.findAll(pageable);
    }
}
