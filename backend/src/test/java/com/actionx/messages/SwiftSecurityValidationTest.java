package com.actionx.messages;

import com.actionx.audit.service.AuditService;
import com.actionx.common.events.DomainEventPublisher;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.repository.EventRepository;
import com.actionx.messages.domain.ProcessingStatus;
import com.actionx.messages.domain.SwiftMessage;
import com.actionx.messages.dto.SwiftMessageInput;
import com.actionx.messages.parser.SwiftMessageParser;
import com.actionx.messages.repository.EventMessageLinkRepository;
import com.actionx.messages.repository.SwiftMessageRepository;
import com.actionx.messages.service.MessageService;
import com.actionx.securities.domain.SecurityMaster;
import com.actionx.securities.service.SecurityService;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

class SwiftSecurityValidationTest {

    private SwiftMessageParser parser;
    private SwiftMessageRepository messageRepository;
    private EventRepository eventRepository;
    private EventMessageLinkRepository eventMessageLinkRepository;
    private AuditService auditService;
    private DomainEventPublisher publisher;
    private SecurityService securityService;
    private MessageService messageService;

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

        Mockito.when(messageRepository.save(ArgumentMatchers.any(SwiftMessage.class))).thenAnswer(i -> i.getArgument(0));
        Mockito.when(eventRepository.save(ArgumentMatchers.any(CorporateActionEvent.class))).thenAnswer(i -> i.getArgument(0));
        Mockito.when(eventRepository.findByEventRef(ArgumentMatchers.anyString())).thenReturn(Optional.empty());
    }

    @Test
    void testValidMt564WithRegisteredActiveSecurityCreatesEvent() {
        String validMt564Payload = """
                :16R:GENL
                :20C::CORP//AXDV260001
                :20C::SEME//AX564260001
                :23G:NEWM
                :22F::CAEV//DVCA
                :22F::CAMV//MAND
                :16S:GENL
                :16R:USECU
                :35B:ISIN US0378331005
                Apple Inc.
                :16S:USECU
                """;

        SecurityMaster aapl = new SecurityMaster("SEC-AAPL-001", "US0378331005", "AAPL", "Apple Inc.", "Apple Inc.", "EQUITY", "USD", "US", "US", "ACTIVE");
        Mockito.when(securityService.validateSecurityForMessage("US0378331005"))
                .thenReturn(new SecurityService.SecurityValidationResult(true, "SECURITY_VALIDATED", "Passed", aapl));

        SwiftMessageInput input = new SwiftMessageInput(validMt564Payload);
        SwiftMessage msg = messageService.ingest(input);

        Assertions.assertNotNull(msg);
        Assertions.assertEquals(ProcessingStatus.PROCESSED, msg.getProcessingStatus());
        Mockito.verify(eventRepository, Mockito.times(1)).save(ArgumentMatchers.any(CorporateActionEvent.class));
    }

    @Test
    void testInvalidMt564WithUnknownSecurityFailsValidationAndDoesNotCreateEvent() {
        String invalidMt564Payload = """
                :16R:GENL
                :20C::CORP//AXDV269999
                :20C::SEME//AX564269999
                :23G:NEWM
                :22F::CAEV//DVCA
                :22F::CAMV//MAND
                :16S:GENL
                :16R:USECU
                :35B:ISIN US9999999999
                Unknown Corp
                :16S:USECU
                """;

        Mockito.when(securityService.validateSecurityForMessage("US9999999999"))
                .thenReturn(new SecurityService.SecurityValidationResult(false, "SECURITY_VALIDATION_FAILED", "Security with ISIN US9999999999 was not found in ActionX Securities.", null));

        SwiftMessageInput input = new SwiftMessageInput(invalidMt564Payload);
        SwiftMessage msg = messageService.ingest(input);

        Assertions.assertNotNull(msg);
        Assertions.assertEquals(ProcessingStatus.SECURITY_VALIDATION_FAILED, msg.getProcessingStatus());
        Assertions.assertTrue(msg.getValidationErrors().contains("was not found in ActionX Securities"));
        Mockito.verify(eventRepository, Mockito.never()).save(ArgumentMatchers.any(CorporateActionEvent.class));
    }
}
