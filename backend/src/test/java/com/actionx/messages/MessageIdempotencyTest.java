package com.actionx.messages;

import com.actionx.audit.service.AuditService;
import com.actionx.common.events.DomainEventPublisher;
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
import com.actionx.messages.parser.SwiftMessageParser;
import com.actionx.messages.repository.EventMessageLinkRepository;
import com.actionx.messages.repository.SwiftMessageRepository;
import com.actionx.messages.service.MessageService;
import com.actionx.securities.domain.SecurityMaster;
import com.actionx.securities.service.SecurityService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.dao.DataIntegrityViolationException;

class MessageIdempotencyTest {

    private SwiftMessageParser parser;
    private SwiftMessageRepository messageRepository;
    private EventRepository eventRepository;
    private EventMessageLinkRepository eventMessageLinkRepository;
    private AuditService auditService;
    private DomainEventPublisher publisher;
    private SecurityService securityService;
    private MessageService messageService;

    private static final String MT564_PAYLOAD_1 = """
            :16R:GENL
            :20C::CORP//AXDV260088
            :20C::SEME//AX564260088
            :23G:NEWM
            :22F::CAEV//DVCA
            :22F::CAMV//MAND
            :16S:GENL
            :16R:USECU
            :35B:ISIN US0378331005
            Apple Inc.
            :16S:USECU
            """;

    private static final String MT564_PAYLOAD_DUP = """
            :16R:GENL
            :20C::CORP//AXDV260088
            :20C::SEME//AX564260099
            :23G:NEWM
            :22F::CAEV//DVCA
            :22F::CAMV//MAND
            :16S:GENL
            :16R:USECU
            :35B:ISIN US0378331005
            Apple Inc.
            :16S:USECU
            """;

    @BeforeEach
    void setUp() {
        parser = new SwiftMessageParser();
        messageRepository = Mockito.mock(SwiftMessageRepository.class);
        eventRepository = Mockito.mock(EventRepository.class);
        eventMessageLinkRepository = Mockito.mock(EventMessageLinkRepository.class);
        auditService = Mockito.mock(AuditService.class);
        publisher = Mockito.mock(DomainEventPublisher.class);
        securityService = Mockito.mock(SecurityService.class);

        messageService = new MessageService(parser, messageRepository, eventRepository, eventMessageLinkRepository, auditService, publisher, securityService);

        SecurityMaster aapl = new SecurityMaster("SEC-AAPL-001", "US0378331005", "AAPL", "Apple Inc.", "Apple Inc.", "EQUITY", "USD", "US", "US", "ACTIVE");
        Mockito.when(securityService.validateSecurityForMessage("US0378331005"))
                .thenReturn(new SecurityService.SecurityValidationResult(true, "SECURITY_VALIDATED", "Passed", aapl));

        Mockito.when(messageRepository.save(ArgumentMatchers.any(SwiftMessage.class))).thenAnswer(i -> i.getArgument(0));
        Mockito.when(eventRepository.save(ArgumentMatchers.any(CorporateActionEvent.class))).thenAnswer(i -> i.getArgument(0));
        Mockito.when(eventMessageLinkRepository.save(ArgumentMatchers.any(EventMessageLink.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void testFirstMt564IsAcceptedAndCreatesEvent() {
        Mockito.when(eventRepository.findByEventRef("AXDV260088")).thenReturn(Optional.empty());

        SwiftMessageInput input = new SwiftMessageInput(MT564_PAYLOAD_1);
        SwiftMessage msg = messageService.ingest(input);

        Assertions.assertNotNull(msg);
        Assertions.assertEquals(ValidationStatus.ACCEPTED, msg.getValidationStatus());
        Mockito.verify(eventRepository, Mockito.times(1)).save(ArgumentMatchers.any(CorporateActionEvent.class));
        Mockito.verify(eventMessageLinkRepository, Mockito.times(1)).save(ArgumentMatchers.any(EventMessageLink.class));
        Mockito.verify(auditService, Mockito.atLeastOnce()).record(
                ArgumentMatchers.eq("MESSAGE"),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.eq("MESSAGE_ACCEPTED"),
                ArgumentMatchers.any(),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.anyString()
        );
    }

    @Test
    void testSecondMt564ForSameEventIsRejectedAsDuplicateMessage() {
        CorporateActionEvent existingEvent = new CorporateActionEvent("AXDV260088", "US0378331005", "Apple Inc.", ActionType.MAND, CorporateActionType.DIVIDEND, EventStatus.PENDING_APPROVAL, Priority.HIGH);
        existingEvent.setId(UUID.randomUUID());

        Mockito.when(eventRepository.findByEventRef("AXDV260088")).thenReturn(Optional.of(existingEvent));
        Mockito.when(eventMessageLinkRepository.existsByEventIdAndLinkType(existingEvent.getId(), "ACCEPTED_MT564")).thenReturn(true);

        SwiftMessage origMsg = new SwiftMessage("AX564260088", MessageType.MT564, MT564_PAYLOAD_1, "corr-1");
        origMsg.markAccepted();
        origMsg.setSeme("AX564260088");
        Mockito.when(messageRepository.findFirstByEventRefAndMessageTypeAndValidationStatus("AXDV260088", MessageType.MT564, ValidationStatus.ACCEPTED))
                .thenReturn(Optional.of(origMsg));

        SwiftMessageInput duplicateInput = new SwiftMessageInput(MT564_PAYLOAD_DUP);
        SwiftMessage duplicateMsg = messageService.ingest(duplicateInput);

        Assertions.assertNotNull(duplicateMsg);
        Assertions.assertEquals(ProcessingStatus.FAILED, duplicateMsg.getProcessingStatus());
        Assertions.assertEquals(ValidationStatus.DUPLICATE_MESSAGE, duplicateMsg.getValidationStatus());
        Assertions.assertTrue(duplicateMsg.getValidationErrors().contains("An MT564 message has already been accepted for Event AXDV260088"));

        // Verify NO second event is saved
        Mockito.verify(eventRepository, Mockito.never()).save(ArgumentMatchers.any(CorporateActionEvent.class));

        // Verify duplicate audit event recorded
        Mockito.verify(auditService, Mockito.atLeastOnce()).record(
                ArgumentMatchers.eq("MESSAGE"),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.eq("DUPLICATE_MESSAGE_DETECTED"),
                ArgumentMatchers.any(),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.anyString()
        );
    }

    @Test
    void testConcurrentKafkaDuplicateHandledGracefullyByDatabaseConstraint() {
        CorporateActionEvent event = new CorporateActionEvent("AXDV260088", "US0378331005", "Apple Inc.", ActionType.MAND, CorporateActionType.DIVIDEND, EventStatus.PENDING_APPROVAL, Priority.HIGH);
        event.setId(UUID.randomUUID());

        Mockito.when(eventRepository.findByEventRef("AXDV260088")).thenReturn(Optional.empty()).thenReturn(Optional.of(event));
        Mockito.when(eventRepository.save(ArgumentMatchers.any(CorporateActionEvent.class))).thenReturn(event);

        // Simulate DB-level unique constraint violation when saving ACCEPTED_MT564 link
        Mockito.doThrow(new DataIntegrityViolationException("duplicate key value violates unique constraint idx_unique_accepted_mt564_per_event"))
                .when(eventMessageLinkRepository).save(ArgumentMatchers.argThat(link -> "ACCEPTED_MT564".equals(link.getLinkType())));

        SwiftMessageInput input = new SwiftMessageInput(MT564_PAYLOAD_1);
        SwiftMessage msg = messageService.ingest(input);

        Assertions.assertNotNull(msg);
        Assertions.assertEquals(ProcessingStatus.FAILED, msg.getProcessingStatus());
        Assertions.assertEquals(ValidationStatus.DUPLICATE_MESSAGE, msg.getValidationStatus());
        Assertions.assertTrue(msg.getValidationErrors().contains("An MT564 message has already been accepted for Event AXDV260088"));
    }
}
