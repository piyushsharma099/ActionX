package com.actionx.clients.service;

import com.actionx.audit.service.AuditService;
import com.actionx.clients.domain.Account;
import com.actionx.clients.domain.Client;
import com.actionx.clients.domain.Party;
import com.actionx.clients.dto.Client360Dto;
import com.actionx.clients.dto.ClientInput;
import com.actionx.clients.dto.ClientSearchCriteria;
import com.actionx.clients.repository.AccountRepository;
import com.actionx.clients.repository.ClientRepository;
import com.actionx.clients.repository.PartyRepository;
import com.actionx.common.api.BusinessException;
import com.actionx.entitlements.domain.Entitlement;
import com.actionx.entitlements.repository.EntitlementRepository;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.repository.EventRepository;
import com.actionx.instructions.domain.Instruction;
import com.actionx.instructions.repository.InstructionRepository;
import com.actionx.messages.domain.SwiftMessage;
import com.actionx.messages.repository.SwiftMessageRepository;
import com.actionx.positions.domain.Position;
import com.actionx.positions.repository.PositionRepository;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.reconciliation.repository.ReconciliationBreakRepository;
import com.actionx.settlement.domain.Settlement;
import com.actionx.settlement.repository.SettlementRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientService {

    private static final Logger log = LoggerFactory.getLogger(ClientService.class);

    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;
    private final PartyRepository partyRepository;
    private final PositionRepository positionRepository;
    private final EventRepository eventRepository;
    private final EntitlementRepository entitlementRepository;
    private final InstructionRepository instructionRepository;
    private final SettlementRepository settlementRepository;
    private final ReconciliationBreakRepository reconBreakRepository;
    private final SwiftMessageRepository messageRepository;
    private final AuditService audit;

    public ClientService(ClientRepository clientRepository, AccountRepository accountRepository,
                         PartyRepository partyRepository, PositionRepository positionRepository,
                         EventRepository eventRepository, EntitlementRepository entitlementRepository,
                         InstructionRepository instructionRepository, SettlementRepository settlementRepository,
                         ReconciliationBreakRepository reconBreakRepository, SwiftMessageRepository messageRepository,
                         AuditService audit) {
        this.clientRepository = clientRepository;
        this.accountRepository = accountRepository;
        this.partyRepository = partyRepository;
        this.positionRepository = positionRepository;
        this.eventRepository = eventRepository;
        this.entitlementRepository = entitlementRepository;
        this.instructionRepository = instructionRepository;
        this.settlementRepository = settlementRepository;
        this.reconBreakRepository = reconBreakRepository;
        this.messageRepository = messageRepository;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<Client> search(ClientSearchCriteria criteria, Pageable pageable) {
        Specification<Client> spec = (root, q, cb) -> cb.conjunction();

        if (criteria != null) {
            if (criteria.clientId() != null && !criteria.clientId().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("clientId")), "%" + criteria.clientId().trim().toLowerCase() + "%"));
            }
            if (criteria.name() != null && !criteria.name().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("name")), "%" + criteria.name().trim().toLowerCase() + "%"));
            }
            if (criteria.clientType() != null && !criteria.clientType().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.equal(root.get("clientType"), criteria.clientType().trim()));
            }
            if (criteria.bic() != null && !criteria.bic().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("bic")), "%" + criteria.bic().trim().toLowerCase() + "%"));
            }
            if (criteria.lei() != null && !criteria.lei().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.like(cb.lower(root.get("lei")), "%" + criteria.lei().trim().toLowerCase() + "%"));
            }
            if (criteria.country() != null && !criteria.country().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.equal(root.get("country"), criteria.country().trim()));
            }
            if (criteria.status() != null && !criteria.status().isBlank()) {
                spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), criteria.status().trim()));
            }
            if (criteria.query() != null && !criteria.query().isBlank()) {
                String term = "%" + criteria.query().trim().toLowerCase() + "%";
                spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("clientId")), term),
                    cb.like(cb.lower(root.get("name")), term),
                    cb.like(cb.lower(root.get("bic")), term),
                    cb.like(cb.lower(root.get("lei")), term)
                ));
            }
        }

        return clientRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public Optional<Client> findById(UUID id) {
        return clientRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Client> findByClientId(String clientId) {
        if (clientId == null || clientId.isBlank()) return Optional.empty();
        return clientRepository.findByClientId(clientId.trim());
    }

    @Transactional(readOnly = true)
    public Client360Dto getClient360(String identifier) {
        Optional<Client> clientOpt = Optional.empty();
        try {
            UUID id = UUID.fromString(identifier);
            clientOpt = clientRepository.findById(id);
        } catch (IllegalArgumentException e) {
            clientOpt = clientRepository.findByClientId(identifier.trim());
            if (clientOpt.isEmpty()) {
                clientOpt = clientRepository.findByBic(identifier.trim());
            }
        }

        Client client = clientOpt.orElseThrow(() -> 
            new BusinessException(HttpStatus.NOT_FOUND, "CLIENT_NOT_FOUND", "Client not found with identifier: " + identifier));

        List<Account> accounts = accountRepository.findByClientId(client.getId());
        List<Position> positions = positionRepository.findByClientId(client.getId());

        List<String> accountNums = accounts.stream().map(Account::getAccountId).toList();
        
        List<Entitlement> entitlements = entitlementRepository.findAll().stream()
                .filter(e -> (e.getAccount() != null && accountNums.contains(e.getAccount())) || client.getId().equals(e.getClientId()))
                .toList();

        List<Instruction> instructions = instructionRepository.findAll().stream()
                .filter(i -> (i.getAccount() != null && accountNums.contains(i.getAccount())) || client.getId().equals(i.getClientId()))
                .toList();

        List<Settlement> settlements = settlementRepository.findAll().stream()
                .filter(s -> (s.getAccount() != null && accountNums.contains(s.getAccount())) || client.getId().equals(s.getClientId()))
                .toList();

        List<ReconciliationBreak> reconBreaks = reconBreakRepository.findAll().stream()
                .filter(r -> (r.getAccount() != null && accountNums.contains(r.getAccount())) || client.getId().equals(r.getClientId()))
                .toList();

        List<CorporateActionEvent> events = eventRepository.findAll();

        List<SwiftMessage> messages = messageRepository.findAll().stream()
                .filter(m -> (m.getSender() != null && m.getSender().equalsIgnoreCase(client.getBic()))
                        || (m.getReceiver() != null && m.getReceiver().equalsIgnoreCase(client.getBic()))
                        || (m.getRawMessage() != null && (m.getRawMessage().contains(client.getClientId()) || (client.getBic() != null && m.getRawMessage().contains(client.getBic())))))
                .toList();

        long activeEventsCount = events.size();

        return new Client360Dto(client, accounts, positions, events, entitlements, instructions, settlements, reconBreaks, messages, activeEventsCount);
    }

    @Transactional
    public Client create(ClientInput input, String username) {
        log.info("[ClientService] Creating new client ID={}, Name={}", input.clientId(), input.name());
        if (clientRepository.existsByClientId(input.clientId().trim())) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_CLIENT_ID", "Client ID " + input.clientId() + " already exists.");
        }
        Client client = new Client(
            input.clientId().trim(),
            input.name().trim(),
            input.clientType().trim().toUpperCase(),
            input.bic() != null ? input.bic().trim().toUpperCase() : null,
            input.lei() != null ? input.lei().trim().toUpperCase() : null,
            input.country().trim().toUpperCase(),
            input.baseCurrency() != null ? input.baseCurrency().trim().toUpperCase() : "USD",
            input.status() != null ? input.status().trim().toUpperCase() : "ACTIVE",
            input.contactInformation()
        );
        Client saved = clientRepository.save(client);
        audit.record("CLIENT", saved.getId().toString(), "CLIENT_CREATED", null, username, "Created client " + saved.getClientId(), null);
        return saved;
    }

    @Transactional
    public Client update(UUID id, ClientInput input, String username) {
        Client client = clientRepository.findById(id).orElseThrow(() ->
            new BusinessException(HttpStatus.NOT_FOUND, "CLIENT_NOT_FOUND", "Client not found with ID: " + id));

        client.setName(input.name().trim());
        client.setClientType(input.clientType().trim().toUpperCase());
        client.setBic(input.bic() != null ? input.bic().trim().toUpperCase() : null);
        client.setLei(input.lei() != null ? input.lei().trim().toUpperCase() : null);
        client.setCountry(input.country().trim().toUpperCase());
        if (input.baseCurrency() != null) client.setBaseCurrency(input.baseCurrency().trim().toUpperCase());
        if (input.status() != null) client.setStatus(input.status().trim().toUpperCase());
        client.setContactInformation(input.contactInformation());

        Client saved = clientRepository.save(client);
        audit.record("CLIENT", saved.getId().toString(), "CLIENT_UPDATED", null, username, "Updated client " + saved.getClientId(), null);
        return saved;
    }

    @Transactional
    public Client deactivate(UUID id, String reason, String username) {
        Client client = clientRepository.findById(id).orElseThrow(() ->
            new BusinessException(HttpStatus.NOT_FOUND, "CLIENT_NOT_FOUND", "Client not found with ID: " + id));

        client.setStatus("INACTIVE");
        Client saved = clientRepository.save(client);
        audit.record("CLIENT", saved.getId().toString(), "CLIENT_DEACTIVATED", null, username, "Deactivated client " + saved.getClientId() + " (Reason: " + reason + ")", null);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Account> getAccountsByClient(UUID clientId) {
        return accountRepository.findByClientId(clientId);
    }
}
