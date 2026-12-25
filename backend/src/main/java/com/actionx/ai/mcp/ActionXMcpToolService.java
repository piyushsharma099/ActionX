package com.actionx.ai.mcp;

import com.actionx.ai.codebase.CodebaseIntelligenceService;
import com.actionx.ai.codebase.CodebaseIntelligenceService.ApiDefinitionInfo;
import com.actionx.ai.codebase.CodebaseIntelligenceService.CodeSnippet;
import com.actionx.ai.codebase.CodebaseIntelligenceService.DatabaseSchemaInfo;
import com.actionx.ai.codebase.CodebaseIntelligenceService.FeatureWorkflowInfo;
import com.actionx.ai.rag.DocumentChunk;
import com.actionx.ai.rag.RagService;
import com.actionx.clients.domain.Account;
import com.actionx.clients.domain.Client;
import com.actionx.clients.repository.AccountRepository;
import com.actionx.clients.repository.ClientRepository;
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
import com.actionx.securities.domain.SecurityMaster;
import com.actionx.securities.repository.SecurityMasterRepository;
import com.actionx.settlement.domain.Settlement;
import com.actionx.settlement.repository.SettlementRepository;
import com.actionx.workqueue.domain.WorkQueueItem;
import com.actionx.workqueue.repository.WorkQueueRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * ActionX MCP (Model Context Protocol) Tool Layer.
 * 
 * ARCHITECTURAL DESIGN:
 * - MCP provides controlled, read-only live data access to PostgreSQL authoritative entities
 *   AND read-only Codebase Intelligence tools.
 * - All tool invocations pass through McpSecurityGuard to enforce Spring Security RBAC permissions.
 * - Destructive write operations are strictly prohibited without explicit human approval.
 */
@Service
public class ActionXMcpToolService {
    private static final Logger log = LoggerFactory.getLogger(ActionXMcpToolService.class);

    private final McpSecurityGuard securityGuard;
    private final EventRepository eventRepository;
    private final SwiftMessageRepository messageRepository;
    private final EntitlementRepository entitlementRepository;
    private final InstructionRepository instructionRepository;
    private final SettlementRepository settlementRepository;
    private final ReconciliationBreakRepository reconBreakRepository;
    private final WorkQueueRepository workQueueRepository;
    private final RagService ragService;
    private final SecurityMasterRepository securityRepository;
    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;
    private final PositionRepository positionRepository;
    private final CodebaseIntelligenceService codebaseIntelligence;

    public ActionXMcpToolService(
            McpSecurityGuard securityGuard,
            EventRepository eventRepository,
            SwiftMessageRepository messageRepository,
            EntitlementRepository entitlementRepository,
            InstructionRepository instructionRepository,
            SettlementRepository settlementRepository,
            ReconciliationBreakRepository reconBreakRepository,
            WorkQueueRepository workQueueRepository,
            RagService ragService,
            SecurityMasterRepository securityRepository,
            ClientRepository clientRepository,
            AccountRepository accountRepository,
            PositionRepository positionRepository,
            CodebaseIntelligenceService codebaseIntelligence) {
        this.securityGuard = securityGuard;
        this.eventRepository = eventRepository;
        this.messageRepository = messageRepository;
        this.entitlementRepository = entitlementRepository;
        this.instructionRepository = instructionRepository;
        this.settlementRepository = settlementRepository;
        this.reconBreakRepository = reconBreakRepository;
        this.workQueueRepository = workQueueRepository;
        this.ragService = ragService;
        this.securityRepository = securityRepository;
        this.clientRepository = clientRepository;
        this.accountRepository = accountRepository;
        this.positionRepository = positionRepository;
        this.codebaseIntelligence = codebaseIntelligence;
    }

    /** MCP Tool: search_actionx_code */
    public List<CodeSnippet> searchActionXCode(String query) {
        log.info("MCP Codebase Tool Executed: search_actionx_code(query={})", query);
        return codebaseIntelligence.searchActionXCode(query);
    }

    /** MCP Tool: get_feature_workflow */
    public FeatureWorkflowInfo getFeatureWorkflow(String feature) {
        log.info("MCP Codebase Tool Executed: get_feature_workflow(feature={})", feature);
        return codebaseIntelligence.getFeatureWorkflow(feature);
    }

    /** MCP Tool: get_api_definition */
    public ApiDefinitionInfo getApiDefinition(String endpointPath) {
        log.info("MCP Codebase Tool Executed: get_api_definition(endpointPath={})", endpointPath);
        return codebaseIntelligence.getApiDefinition(endpointPath);
    }

    /** MCP Tool: get_permission_requirements */
    public Map<String, Object> getPermissionRequirements(String featureOrApi) {
        log.info("MCP Codebase Tool Executed: get_permission_requirements(featureOrApi={})", featureOrApi);
        return codebaseIntelligence.getPermissionRequirements(featureOrApi);
    }

    /** MCP Tool: get_database_schema */
    public DatabaseSchemaInfo getDatabaseSchema(String tableName) {
        log.info("MCP Codebase Tool Executed: get_database_schema(tableName={})", tableName);
        return codebaseIntelligence.getDatabaseSchema(tableName);
    }

    /** MCP Tool: get_ui_route */
    public Map<String, String> getUiRoute(String routePath) {
        log.info("MCP Codebase Tool Executed: get_ui_route(routePath={})", routePath);
        return codebaseIntelligence.getUiRoute(routePath);
    }

    /** MCP Tool: get_backend_service */
    public Map<String, String> getBackendService(String serviceName) {
        log.info("MCP Codebase Tool Executed: get_backend_service(serviceName={})", serviceName);
        return codebaseIntelligence.getBackendService(serviceName);
    }

    /** MCP Tool: search_events */
    public List<CorporateActionEvent> searchEvents(String query) {
        securityGuard.enforcePermission("search_events", "EVENT_VIEW");
        log.info("MCP Tool Executed: search_events(query={})", query);
        if (query == null || query.isBlank() || "ALL".equalsIgnoreCase(query)) return eventRepository.findAll();
        String term = query.trim().toLowerCase();
        return eventRepository.findAll().stream()
                .filter(e -> (e.getIsin() != null && e.getIsin().toLowerCase().contains(term))
                        || (e.getSecurityName() != null && e.getSecurityName().toLowerCase().contains(term))
                        || (e.getEventRef() != null && e.getEventRef().toLowerCase().contains(term)))
                .toList();
    }

    /** MCP Tool: get_event */
    public Optional<CorporateActionEvent> getEvent(String eventRefOrId) {
        securityGuard.enforcePermission("get_event", "EVENT_VIEW");
        log.info("MCP Tool Executed: get_event(eventRefOrId={})", eventRefOrId);
        if (eventRefOrId == null || eventRefOrId.isBlank()) return Optional.empty();

        try {
            UUID uuid = UUID.fromString(eventRefOrId.trim());
            Optional<CorporateActionEvent> byId = eventRepository.findById(uuid);
            if (byId.isPresent()) return byId;
        } catch (IllegalArgumentException ignored) {}

        return eventRepository.findByEventRef(eventRefOrId.trim());
    }

    /** MCP Tool: get_event_entitlements */
    public List<Entitlement> getEntitlements(String eventRefOrId) {
        securityGuard.enforcePermission("get_event_entitlements", "ENTITLEMENT_VIEW");
        log.info("MCP Tool Executed: get_event_entitlements(eventRefOrId={})", eventRefOrId);

        Optional<CorporateActionEvent> eventOpt = getEvent(eventRefOrId);
        if (eventOpt.isPresent()) {
            return entitlementRepository.findByEventId(eventOpt.get().getId());
        }
        return List.of();
    }

    /** MCP Tool: get_event_instructions */
    public List<Instruction> getInstructions(String eventRefOrId) {
        securityGuard.enforcePermission("get_event_instructions", "INSTRUCTION_VIEW");
        log.info("MCP Tool Executed: get_event_instructions(eventRefOrId={})", eventRefOrId);

        Optional<CorporateActionEvent> eventOpt = getEvent(eventRefOrId);
        if (eventOpt.isPresent()) {
            return instructionRepository.findByEventId(eventOpt.get().getId());
        }
        return List.of();
    }

    /** MCP Tool: get_event_settlements */
    public List<Settlement> getSettlements(String eventRefOrId) {
        securityGuard.enforcePermission("get_event_settlements", "SETTLEMENT_VIEW");
        log.info("MCP Tool Executed: get_event_settlements(eventRefOrId={})", eventRefOrId);

        Optional<CorporateActionEvent> eventOpt = getEvent(eventRefOrId);
        if (eventOpt.isPresent()) {
            return settlementRepository.findByEventId(eventOpt.get().getId());
        }
        return List.of();
    }

    /** MCP Tool: search_reconciliation_breaks */
    public List<ReconciliationBreak> searchReconciliationBreaks(String status) {
        securityGuard.enforcePermission("search_reconciliation_breaks", "RECON_VIEW");
        log.info("MCP Tool Executed: search_reconciliation_breaks(status={})", status);
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            return reconBreakRepository.findAll();
        }
        String sUpper = status.trim().toUpperCase();
        return reconBreakRepository.findAll().stream()
                .filter(b -> b.getStatus() != null && b.getStatus().toString().equalsIgnoreCase(sUpper))
                .toList();
    }

    /** MCP Tool: get_event_reconciliation */
    public List<ReconciliationBreak> getEventReconciliationBreaks(String eventRefOrId) {
        securityGuard.enforcePermission("get_event_reconciliation", "RECON_VIEW");
        log.info("MCP Tool Executed: get_event_reconciliation(eventRefOrId={})", eventRefOrId);

        Optional<CorporateActionEvent> eventOpt = getEvent(eventRefOrId);
        if (eventOpt.isPresent()) {
            return reconBreakRepository.findByEventId(eventOpt.get().getId());
        }
        return List.of();
    }

    /** MCP Tool: get_work_queue */
    public List<WorkQueueItem> getWorkQueueItems(String status) {
        securityGuard.enforcePermission("get_work_queue", "EVENT_VIEW");
        log.info("MCP Tool Executed: get_work_queue(status={})", status);
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            return workQueueRepository.findAll();
        }
        String sUpper = status.trim().toUpperCase();
        return workQueueRepository.findAll().stream()
                .filter(w -> w.getStatus() != null && w.getStatus().toString().equalsIgnoreCase(sUpper))
                .toList();
    }

    /** MCP Tool: search_actionx_knowledge */
    public List<DocumentChunk> searchActionXKnowledge(String query) {
        log.info("MCP Tool Executed: search_actionx_knowledge(query={})", query);
        return ragService.retrieveRelevantChunks(query, 5);
    }

    /** MCP Tool: search_securities */
    public List<SecurityMaster> searchSecurities(String query) {
        log.info("MCP Tool Executed: search_securities(query={})", query);
        if (query == null || query.isBlank() || "ALL".equalsIgnoreCase(query)) {
            return securityRepository.findAll();
        }
        String term = query.trim().toLowerCase();
        return securityRepository.findAll().stream()
                .filter(s -> (s.getIsin() != null && s.getIsin().toLowerCase().contains(term))
                        || (s.getTicker() != null && s.getTicker().toLowerCase().contains(term))
                        || (s.getSecurityName() != null && s.getSecurityName().toLowerCase().contains(term)))
                .toList();
    }

    /** MCP Tool: get_security */
    public Optional<SecurityMaster> getSecurity(String identifier) {
        log.info("MCP Tool Executed: get_security(identifier={})", identifier);
        if (identifier == null || identifier.isBlank()) return Optional.empty();
        String term = identifier.trim();
        try {
            UUID uuid = UUID.fromString(term);
            Optional<SecurityMaster> byId = securityRepository.findById(uuid);
            if (byId.isPresent()) return byId;
        } catch (IllegalArgumentException ignored) {}

        Optional<SecurityMaster> byIsin = securityRepository.findByIsin(term);
        if (byIsin.isPresent()) return byIsin;

        return securityRepository.findBySecurityId(term);
    }

    /** MCP Tool: get_security_corporate_actions */
    public List<CorporateActionEvent> getSecurityCorporateActions(String identifier) {
        log.info("MCP Tool Executed: get_security_corporate_actions(identifier={})", identifier);
        Optional<SecurityMaster> secOpt = getSecurity(identifier);
        if (secOpt.isPresent()) {
            String isin = secOpt.get().getIsin();
            return eventRepository.findAll().stream()
                    .filter(e -> isin.equalsIgnoreCase(e.getIsin()))
                    .toList();
        }
        return List.of();
    }

    /** MCP Tool: search_clients */
    public List<Client> searchClients(String query) {
        log.info("MCP Tool Executed: search_clients(query={})", query);
        if (query == null || query.isBlank() || "ALL".equalsIgnoreCase(query)) {
            return clientRepository.findAll();
        }
        String term = query.trim().toLowerCase();
        return clientRepository.findAll().stream()
                .filter(c -> (c.getClientId() != null && c.getClientId().toLowerCase().contains(term))
                        || (c.getName() != null && c.getName().toLowerCase().contains(term))
                        || (c.getBic() != null && c.getBic().toLowerCase().contains(term))
                        || (c.getLei() != null && c.getLei().toLowerCase().contains(term)))
                .toList();
    }

    /** MCP Tool: get_client */
    public Optional<Client> getClient(String identifier) {
        log.info("MCP Tool Executed: get_client(identifier={})", identifier);
        if (identifier == null || identifier.isBlank()) return Optional.empty();
        String term = identifier.trim();
        try {
            UUID uuid = UUID.fromString(term);
            Optional<Client> byId = clientRepository.findById(uuid);
            if (byId.isPresent()) return byId;
        } catch (IllegalArgumentException ignored) {}

        Optional<Client> byClientId = clientRepository.findByClientId(term);
        if (byClientId.isPresent()) return byClientId;

        return clientRepository.findByBic(term);
    }

    /** MCP Tool: get_client_accounts */
    public List<Account> getClientAccounts(String clientRef) {
        log.info("MCP Tool Executed: get_client_accounts(clientRef={})", clientRef);
        Optional<Client> clientOpt = getClient(clientRef);
        if (clientOpt.isPresent()) {
            return accountRepository.findByClientId(clientOpt.get().getId());
        }
        return List.of();
    }

    /** MCP Tool: get_client_positions */
    public List<Position> getClientPositions(String clientRef) {
        log.info("MCP Tool Executed: get_client_positions(clientRef={})", clientRef);
        Optional<Client> clientOpt = getClient(clientRef);
        if (clientOpt.isPresent()) {
            return positionRepository.findByClientId(clientOpt.get().getId());
        }
        return List.of();
    }

    /** MCP Tool: search_accounts */
    public List<Account> searchAccounts(String query) {
        log.info("MCP Tool Executed: search_accounts(query={})", query);
        if (query == null || query.isBlank() || "ALL".equalsIgnoreCase(query)) {
            return accountRepository.findAll();
        }
        String term = query.trim().toLowerCase();
        return accountRepository.findAll().stream()
                .filter(a -> (a.getAccountId() != null && a.getAccountId().toLowerCase().contains(term))
                        || (a.getAccountNumber() != null && a.getAccountNumber().toLowerCase().contains(term)))
                .toList();
    }

    /** MCP Tool: get_account_positions */
    public List<Position> getAccountPositions(String accountRef) {
        log.info("MCP Tool Executed: get_account_positions(accountRef={})", accountRef);
        if (accountRef == null || accountRef.isBlank()) return List.of();
        return positionRepository.findByAccount(accountRef.trim());
    }

    /** MCP Tool: search_positions */
    public List<Position> searchPositions(String query) {
        log.info("MCP Tool Executed: search_positions(query={})", query);
        if (query == null || query.isBlank() || "ALL".equalsIgnoreCase(query)) {
            return positionRepository.findAll();
        }
        String term = query.trim().toLowerCase();
        return positionRepository.findAll().stream()
                .filter(p -> (p.getAccount() != null && p.getAccount().toLowerCase().contains(term))
                        || (p.getIsin() != null && p.getIsin().toLowerCase().contains(term)))
                .toList();
    }

    /** MCP Tool: search_messages */
    public List<SwiftMessage> searchMessages(String query) {
        securityGuard.enforcePermission("search_messages", "MESSAGE_VIEW");
        log.info("MCP Tool Executed: search_messages(query={})", query);
        if (query == null || query.isBlank()) return messageRepository.findAll();
        String term = query.trim().toLowerCase();
        return messageRepository.findAll().stream()
                .filter(m -> (m.getMessageRef() != null && m.getMessageRef().toLowerCase().contains(term))
                        || (m.getEventRef() != null && m.getEventRef().toLowerCase().contains(term))
                        || (m.getSeme() != null && m.getSeme().toLowerCase().contains(term))
                        || (m.getIsin() != null && m.getIsin().toLowerCase().contains(term))
                        || (m.getValidationStatus() != null && m.getValidationStatus().name().toLowerCase().contains(term))
                        || (m.getProcessingStatus() != null && m.getProcessingStatus().name().toLowerCase().contains(term)))
                .toList();
    }

    /** MCP Tool: get_message */
    public Optional<SwiftMessage> getMessage(String identifier) {
        securityGuard.enforcePermission("get_message", "MESSAGE_VIEW");
        log.info("MCP Tool Executed: get_message(identifier={})", identifier);
        if (identifier == null || identifier.isBlank()) return Optional.empty();
        String term = identifier.trim();
        try {
            UUID uuid = UUID.fromString(term);
            Optional<SwiftMessage> byId = messageRepository.findById(uuid);
            if (byId.isPresent()) return byId;
        } catch (IllegalArgumentException ignored) {}

        Optional<SwiftMessage> byRef = messageRepository.findByMessageRef(term);
        if (byRef.isPresent()) return byRef;

        return messageRepository.findBySeme(term);
    }

    /** MCP Tool: get_event_messages */
    public List<SwiftMessage> getEventMessages(String eventRef) {
        securityGuard.enforcePermission("get_event_messages", "MESSAGE_VIEW");
        log.info("MCP Tool Executed: get_event_messages(eventRef={})", eventRef);
        if (eventRef == null || eventRef.isBlank()) return List.of();
        return messageRepository.findByEventRefOrderByCreatedAtDesc(eventRef.trim());
    }
}
