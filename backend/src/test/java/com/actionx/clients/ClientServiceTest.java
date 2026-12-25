package com.actionx.clients;

import com.actionx.audit.service.AuditService;
import com.actionx.clients.domain.Account;
import com.actionx.clients.domain.Client;
import com.actionx.clients.dto.Client360Dto;
import com.actionx.clients.dto.ClientInput;
import com.actionx.clients.repository.AccountRepository;
import com.actionx.clients.repository.ClientRepository;
import com.actionx.clients.repository.PartyRepository;
import com.actionx.clients.service.ClientService;
import com.actionx.entitlements.repository.EntitlementRepository;
import com.actionx.events.repository.EventRepository;
import com.actionx.instructions.repository.InstructionRepository;
import com.actionx.messages.repository.SwiftMessageRepository;
import com.actionx.positions.domain.Position;
import com.actionx.positions.repository.PositionRepository;
import com.actionx.reconciliation.repository.ReconciliationBreakRepository;
import com.actionx.settlement.repository.SettlementRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

class ClientServiceTest {

    private ClientRepository clientRepository;
    private AccountRepository accountRepository;
    private PartyRepository partyRepository;
    private PositionRepository positionRepository;
    private EventRepository eventRepository;
    private EntitlementRepository entitlementRepository;
    private InstructionRepository instructionRepository;
    private SettlementRepository settlementRepository;
    private ReconciliationBreakRepository reconBreakRepository;
    private SwiftMessageRepository messageRepository;
    private AuditService audit;

    private ClientService clientService;

    @BeforeEach
    void setUp() {
        clientRepository = Mockito.mock(ClientRepository.class);
        accountRepository = Mockito.mock(AccountRepository.class);
        partyRepository = Mockito.mock(PartyRepository.class);
        positionRepository = Mockito.mock(PositionRepository.class);
        eventRepository = Mockito.mock(EventRepository.class);
        entitlementRepository = Mockito.mock(EntitlementRepository.class);
        instructionRepository = Mockito.mock(InstructionRepository.class);
        settlementRepository = Mockito.mock(SettlementRepository.class);
        reconBreakRepository = Mockito.mock(ReconciliationBreakRepository.class);
        messageRepository = Mockito.mock(SwiftMessageRepository.class);
        audit = Mockito.mock(AuditService.class);

        clientService = new ClientService(
                clientRepository, accountRepository, partyRepository, positionRepository,
                eventRepository, entitlementRepository, instructionRepository,
                settlementRepository, reconBreakRepository, messageRepository, audit
        );
    }

    @Test
    void testCreateClientSuccess() {
        ClientInput input = new ClientInput("CLI-ABC-001", "ABC Asset Management", "ASSET_MANAGER", "ABCAUS33", "5493001KJ957B9582M12", "US", "USD", "ACTIVE", null);
        Mockito.when(clientRepository.existsByClientId("CLI-ABC-001")).thenReturn(false);
        Mockito.when(clientRepository.save(ArgumentMatchers.any(Client.class))).thenAnswer(i -> {
            Client c = i.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        Client created = clientService.create(input, "admin");
        Assertions.assertNotNull(created);
        Assertions.assertEquals("CLI-ABC-001", created.getClientId());
        Assertions.assertEquals("ABC Asset Management", created.getName());
        Assertions.assertTrue(created.isActive());
    }

    @Test
    void testGetClient360Success() {
        UUID clientId = UUID.randomUUID();
        Client client = new Client("CLI-ABC-001", "ABC Asset Management", "ASSET_MANAGER", "ABCAUS33", "5493001KJ957B9582M12", "US", "USD", "ACTIVE", null);
        client.setId(clientId);

        Account acc = new Account("SAFE-001", clientId, "CLI-ABC-001", "SAFEKEEPING", "ACC-101", "USD", "BNYMUS33", "ACTIVE");
        Position pos = new Position("SAFE-001", UUID.randomUUID(), clientId, "CLI-ABC-001", UUID.randomUUID(), "US0378331005", new BigDecimal("10000"), new BigDecimal("10000"), LocalDate.now(), "USD", "MANUAL");

        Mockito.when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        Mockito.when(accountRepository.findByClientId(clientId)).thenReturn(List.of(acc));
        Mockito.when(positionRepository.findByClientId(clientId)).thenReturn(List.of(pos));
        Mockito.when(entitlementRepository.findAll()).thenReturn(List.of());
        Mockito.when(instructionRepository.findAll()).thenReturn(List.of());
        Mockito.when(settlementRepository.findAll()).thenReturn(List.of());
        Mockito.when(reconBreakRepository.findAll()).thenReturn(List.of());
        Mockito.when(eventRepository.findAll()).thenReturn(List.of());
        Mockito.when(messageRepository.findAll()).thenReturn(List.of());

        Client360Dto dto = clientService.getClient360(clientId.toString());
        Assertions.assertNotNull(dto);
        Assertions.assertEquals("CLI-ABC-001", dto.client().getClientId());
        Assertions.assertEquals(1, dto.accounts().size());
        Assertions.assertEquals(1, dto.positions().size());
    }

    @Test
    void testDeactivateClient() {
        UUID clientId = UUID.randomUUID();
        Client client = new Client("CLI-ABC-001", "ABC Asset Management", "ASSET_MANAGER", "ABCAUS33", null, "US", "USD", "ACTIVE", null);
        client.setId(clientId);

        Mockito.when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        Mockito.when(clientRepository.save(ArgumentMatchers.any(Client.class))).thenAnswer(i -> i.getArgument(0));

        Client deactivated = clientService.deactivate(clientId, "Deactivating test", "admin");
        Assertions.assertEquals("INACTIVE", deactivated.getStatus());
        Assertions.assertFalse(deactivated.isActive());
    }
}
