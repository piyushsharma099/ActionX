package com.actionx.events;

import com.actionx.ai.service.AiService;
import com.actionx.audit.domain.AuditRecord;
import com.actionx.audit.repository.AuditRepository;
import com.actionx.entitlements.domain.Entitlement;
import com.actionx.entitlements.repository.EntitlementRepository;
import com.actionx.entitlements.service.EntitlementCalculationService;
import com.actionx.events.domain.ActionType;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.domain.CorporateActionType;
import com.actionx.events.domain.EventStatus;
import com.actionx.events.domain.Priority;
import com.actionx.events.domain.SavedSearch;
import com.actionx.events.dto.EventRequest;
import com.actionx.events.repository.EventRepository;
import com.actionx.events.repository.SavedSearchRepository;
import com.actionx.events.service.EventService;
import com.actionx.instructions.domain.Instruction;
import com.actionx.instructions.domain.InstructionStatus;
import com.actionx.instructions.repository.InstructionRepository;
import com.actionx.messages.domain.SwiftMessage;
import com.actionx.messages.repository.SwiftMessageRepository;
import com.actionx.notifications.domain.Notification;
import com.actionx.notifications.repository.NotificationRepository;
import com.actionx.notifications.repository.NotificationTemplateRepository;
import com.actionx.reconciliation.domain.BreakSeverity;
import com.actionx.reconciliation.domain.BreakStatus;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.reconciliation.repository.ReconciliationBreakRepository;
import com.actionx.settlement.domain.Settlement;
import com.actionx.settlement.domain.SettlementStatus;
import com.actionx.settlement.repository.SettlementRepository;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * =====================================================================================
 * ActionX Corporate Action Events REST Controller
 * =====================================================================================
 * Primary API endpoint controller managing Corporate Action Event lifecycles, searches,
 * single event lookups, position entitlement computations, instruction submissions,
 * settlement tracking, reconciliation breaks, AI prospectus Q&A, and anomaly auditing.
 * =====================================================================================
 */
@RestController
@RequestMapping("/api/events")
public class EventController {
    private static final Logger log = LoggerFactory.getLogger(EventController.class);
    private final EventService eventService;
    private final EventRepository events;
    private final EntitlementCalculationService entitlementCalculation;
    private final EntitlementRepository entitlements;
    private final InstructionRepository instructions;
    private final SettlementRepository settlements;
    private final ReconciliationBreakRepository breaks;
    private final SwiftMessageRepository messages;
    private final AuditRepository audit;
    private final SavedSearchRepository savedSearches;
    private final NotificationRepository notifications;
    private final NotificationTemplateRepository templates;
    private final AiService aiService;

    public EventController(EventService eventService, EventRepository events, EntitlementCalculationService entitlementCalculation,
                           EntitlementRepository entitlements, InstructionRepository instructions, SettlementRepository settlements,
                           ReconciliationBreakRepository breaks, SwiftMessageRepository messages, AuditRepository audit,
                           SavedSearchRepository savedSearches, NotificationRepository notifications,
                           NotificationTemplateRepository templates, AiService aiService) {
        this.eventService = eventService;
        this.events = events;
        this.entitlementCalculation = entitlementCalculation;
        this.entitlements = entitlements;
        this.instructions = instructions;
        this.settlements = settlements;
        this.breaks = breaks;
        this.messages = messages;
        this.audit = audit;
        this.savedSearches = savedSearches;
        this.notifications = notifications;
        this.templates = templates;
        this.aiService = aiService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    Page<CorporateActionEvent> search(
            @RequestParam(required = false) Long eventId,
            @RequestParam(required = false) String eventRef,
            @RequestParam(required = false) String messageRef,
            @RequestParam(required = false) String securityId,
            @RequestParam(required = false) String isin,
            @RequestParam(required = false) String issuer,
            @RequestParam(required = false) List<String> market,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) List<String> currency,
            @RequestParam(required = false) List<ActionType> actionType,
            @RequestParam(required = false) List<CorporateActionType> corporateActionType,
            @RequestParam(required = false) List<EventStatus> status,
            @RequestParam(required = false) List<Priority> priority,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate announcementDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate announcementDateTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exDateTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate recordDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate recordDateTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate electionDeadlineFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate electionDeadlineTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDateTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate settlementDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate settlementDateTo,
            Pageable pageable) {
        long start = System.currentTimeMillis();
        log.info("[EventController] Executing event search query with parameters (eventId={}, eventRef={}, isin={})", eventId, eventRef, isin);
        Page<CorporateActionEvent> result = eventService.search(eventId, eventRef, messageRef, securityId, isin, issuer, market, country, currency,
                actionType, corporateActionType, status, priority, announcementDateFrom, announcementDateTo,
                exDateFrom, exDateTo, recordDateFrom, recordDateTo, electionDeadlineFrom, electionDeadlineTo,
                paymentDateFrom, paymentDateTo, settlementDateFrom, settlementDateTo, pageable);
        log.info("[EventController] Event search query returned {} elements in {} ms", result.getTotalElements(), System.currentTimeMillis() - start);
        return result;
    }

    @GetMapping("/by-event-id/{eventId}")
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    CorporateActionEvent getByEventId(@PathVariable Long eventId) {
        long start = System.currentTimeMillis();
        log.info("[EventController] Fetching single event by numeric eventId={}", eventId);
        CorporateActionEvent event = events.findByEventId(eventId)
                .orElseThrow(() -> new com.actionx.common.api.BusinessException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event ID " + eventId + " not found"));
        log.info("[EventController] Fetched eventId={} ({}) in {} ms", eventId, event.getEventRef(), System.currentTimeMillis() - start);
        return event;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('EVENT_CREATE')")
    CorporateActionEvent create(@Valid @RequestBody EventRequest request) {
        return eventService.create(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    CorporateActionEvent detail(@PathVariable UUID id) {
        return events.findById(id).orElseThrow();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('EVENT_EDIT')")
    CorporateActionEvent update(@PathVariable UUID id, @Valid @RequestBody EventRequest request) {
        return eventService.update(id, request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('EVENT_APPROVE')")
    CorporateActionEvent approve(@PathVariable UUID id) {
        return eventService.approve(id);
    }

    // --- Entitlements ---
    @GetMapping("/{id}/entitlements")
    @PreAuthorize("hasAuthority('ENTITLEMENT_VIEW')")
    List<Entitlement> entitlements(@PathVariable UUID id) { return entitlements.findByEventId(id); }

    @PostMapping("/{id}/entitlements/calculate")
    @PreAuthorize("hasAuthority('ENTITLEMENT_PROCESS')")
    List<Entitlement> calculate(@PathVariable UUID id) { return entitlementCalculation.calculate(id); }

    // --- Instructions ---
    @GetMapping("/{id}/instructions")
    @PreAuthorize("hasAuthority('INSTRUCTION_VIEW')")
    List<Instruction> instructions(@PathVariable UUID id) { return instructions.findByEventId(id); }

    @PostMapping("/{id}/instructions")
    @PreAuthorize("hasAuthority('INSTRUCTION_PROCESS')")
    Instruction createInstruction(@PathVariable UUID id, @RequestBody CreateInstructionRequest req) {
        CorporateActionEvent event = events.findById(id).orElseThrow();
        Instruction instruction = new Instruction(id, req.account(), req.selectedOption(), req.quantity(), event.getElectionDeadline());
        return instructions.save(instruction);
    }

    @PutMapping("/{id}/instructions/{instructionId}/status")
    @PreAuthorize("hasAuthority('INSTRUCTION_PROCESS')")
    Instruction updateInstructionStatus(@PathVariable UUID id, @PathVariable UUID instructionId, @RequestBody StatusPayload payload) {
        Instruction inst = instructions.findById(instructionId).orElseThrow();
        inst.updateStatus(InstructionStatus.valueOf(payload.status()));
        return instructions.save(inst);
    }

    // --- Settlements ---
    @GetMapping("/{id}/settlements")
    @PreAuthorize("hasAuthority('SETTLEMENT_VIEW')")
    List<Settlement> settlements(@PathVariable UUID id) { return settlements.findByEventId(id); }

    @PostMapping("/{id}/settlements")
    @PreAuthorize("hasAuthority('SETTLEMENT_PROCESS')")
    Settlement createSettlement(@PathVariable UUID id, @RequestBody CreateSettlementRequest req) {
        CorporateActionEvent event = events.findById(id).orElseThrow();
        Settlement settlement = new Settlement(id, req.account(), event.getSecurityName(), req.quantity(),
                req.cashAmount(), event.getCurrency(), event.getSettlementDate(), SettlementStatus.PENDING, "SETT-" + UUID.randomUUID().toString().substring(0, 8));
        return settlements.save(settlement);
    }

    @PutMapping("/{id}/settlements/{settlementId}/status")
    @PreAuthorize("hasAuthority('SETTLEMENT_PROCESS')")
    Settlement updateSettlementStatus(@PathVariable UUID id, @PathVariable UUID settlementId, @RequestBody StatusPayload payload) {
        Settlement st = settlements.findById(settlementId).orElseThrow();
        st.updateStatus(SettlementStatus.valueOf(payload.status()));
        return settlements.save(st);
    }

    // --- Reconciliation ---
    @GetMapping("/{id}/reconciliation")
    @PreAuthorize("hasAuthority('RECON_VIEW')")
    List<ReconciliationBreak> reconciliation(@PathVariable UUID id) { return breaks.findByEventId(id); }

    @PostMapping("/{id}/reconciliation/breaks")
    @PreAuthorize("hasAuthority('RECON_RESOLVE')")
    ReconciliationBreak createBreak(@PathVariable UUID id, @RequestBody CreateBreakRequest req) {
        ReconciliationBreak brk = new ReconciliationBreak(id, req.breakType(), req.severity(), req.expectedValue(), req.actualValue());
        return breaks.save(brk);
    }

    @PutMapping("/{id}/reconciliation/breaks/{breakId}/assign")
    @PreAuthorize("hasAuthority('RECON_ASSIGN')")
    ReconciliationBreak assignBreak(@PathVariable UUID id, @PathVariable UUID breakId, @RequestBody AssignPayload payload) {
        ReconciliationBreak brk = breaks.findById(breakId).orElseThrow();
        brk.assign(payload.assignedUser());
        return breaks.save(brk);
    }

    @PutMapping("/{id}/reconciliation/breaks/{breakId}/status")
    @PreAuthorize("hasAuthority('RECON_RESOLVE')")
    ReconciliationBreak updateBreakStatus(@PathVariable UUID id, @PathVariable UUID breakId, @RequestBody BreakStatusPayload payload) {
        ReconciliationBreak brk = breaks.findById(breakId).orElseThrow();
        brk.updateStatus(BreakStatus.valueOf(payload.status()), payload.resolutionNotes());
        if (payload.status().equals("RESOLVED")) {
            events.findById(id).ifPresent(event -> event.updateStatus(EventStatus.COMPLETED));
        }
        return breaks.save(brk);
    }

    // --- Messages ---
    @GetMapping("/{id}/messages")
    @PreAuthorize("hasAuthority('MESSAGE_VIEW')")
    List<SwiftMessage> messages(@PathVariable UUID id) {
        CorporateActionEvent event = events.findById(id).orElseThrow();
        return messages.findByEventRef(event.getEventRef());
    }

    // --- Notifications ---
    @GetMapping("/{id}/notifications")
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    List<Notification> notifications(@PathVariable UUID id) {
        return notifications.findByEventIdOrderByCreatedAtDesc(id);
    }

    @PostMapping("/{id}/notifications/generate")
    @PreAuthorize("hasAuthority('AI_USE')")
    Notification generateNotification(@PathVariable UUID id, @RequestBody GenerateNotificationPayload payload, Principal principal) {
        CorporateActionEvent event = events.findById(id).orElseThrow();
        String templateName = payload.templateName() != null ? payload.templateName() : "Standard Corporate Action Notice";
        String templateVersion = payload.templateVersion() != null ? payload.templateVersion() : "v1.0";

        Map<String, Object> aiResult = aiService.generateNotificationDraft(event.getEventRef(), templateName, principal.getName());
        String draft = String.valueOf(aiResult.getOrDefault("draft", "Notice: Event " + event.getEventRef() + " requires processing."));

        Notification notification = new Notification(id, payload.templateId(), templateName, templateVersion, draft, principal.getName());
        return notifications.save(notification);
    }

    @PostMapping("/{id}/notifications/{notificationId}/approve")
    @PreAuthorize("hasAuthority('AI_APPROVE')")
    Notification approveNotification(@PathVariable UUID id, @PathVariable UUID notificationId, Principal principal) {
        Notification notif = notifications.findById(notificationId).orElseThrow();
        notif.approve(principal.getName());
        return notifications.save(notif);
    }

    // --- AI Event Risk ---
    @PostMapping("/{id}/ai-risk")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> analyzeRisk(@PathVariable UUID id, Principal principal) {
        CorporateActionEvent event = events.findById(id).orElseThrow();
        return aiService.analyzeEventRisk(event, principal.getName());
    }

    // --- Audit ---
    @GetMapping("/{id}/audit")
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    List<AuditRecord> audit(@PathVariable UUID id) {
        CorporateActionEvent event = events.findById(id).orElseThrow();
        List<AuditRecord> records = audit.findTop50ByEntityIdOrderByOccurredAtDesc(event.getEventRef());
        if (records.isEmpty()) {
            records = audit.findTop50ByEntityIdOrderByOccurredAtDesc(id.toString());
        }
        if (records.isEmpty()) {
            records = audit.findTop50ByOrderByOccurredAtDesc();
        }
        return records;
    }

    // --- Saved Searches ---
    @GetMapping("/saved-searches")
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    List<SavedSearch> savedSearches(Principal principal) { return savedSearches.findByUsernameOrderByNameAsc(principal.getName()); }

    @PostMapping("/saved-searches")
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    SavedSearch saveSearch(Principal principal, @RequestBody SavedSearchPayload payload) {
        return savedSearches.save(new SavedSearch(principal.getName(), payload.name(), payload.filtersJson(), payload.sortOrder()));
    }

    @DeleteMapping("/saved-searches/{savedSearchId}")
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    void deleteSavedSearch(@PathVariable UUID savedSearchId) {
        savedSearches.deleteById(savedSearchId);
    }

    public record SavedSearchPayload(String name, String filtersJson, String sortOrder) {}
    public record CreateInstructionRequest(String account, String selectedOption, BigDecimal quantity) {}
    public record CreateSettlementRequest(String account, BigDecimal quantity, BigDecimal cashAmount) {}
    public record CreateBreakRequest(String breakType, BreakSeverity severity, BigDecimal expectedValue, BigDecimal actualValue) {}
    public record StatusPayload(String status) {}
    public record AssignPayload(String assignedUser) {}
    public record BreakStatusPayload(String status, String resolutionNotes) {}
    public record GenerateNotificationPayload(UUID templateId, String templateName, String templateVersion) {}
}
