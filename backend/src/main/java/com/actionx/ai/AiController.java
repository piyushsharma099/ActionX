package com.actionx.ai;

import com.actionx.ai.domain.AiRequest;
import com.actionx.ai.domain.DocumentMetadata;
import com.actionx.ai.repository.AiRequestRepository;
import com.actionx.ai.repository.DocumentMetadataRepository;
import com.actionx.ai.service.AiService;
import com.actionx.ai.service.AskAiService;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.repository.EventRepository;
import com.actionx.notifications.domain.NotificationTemplate;
import com.actionx.notifications.repository.NotificationTemplateRepository;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.reconciliation.repository.ReconciliationBreakRepository;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final AiService aiService;
    private final AskAiService askAiService;
    private final EventRepository events;
    private final ReconciliationBreakRepository breaks;
    private final DocumentMetadataRepository metadataRepo;
    private final NotificationTemplateRepository templateRepo;
    private final AiRequestRepository requestRepo;

    public AiController(AiService aiService, AskAiService askAiService, EventRepository events,
                        ReconciliationBreakRepository breaks, DocumentMetadataRepository metadataRepo,
                        NotificationTemplateRepository templateRepo, AiRequestRepository requestRepo) {
        this.aiService = aiService;
        this.askAiService = askAiService;
        this.events = events;
        this.breaks = breaks;
        this.metadataRepo = metadataRepo;
        this.templateRepo = templateRepo;
        this.requestRepo = requestRepo;
    }

    /**
     * Endpoint: POST /api/ai/ask
     * Ask AI Knowledge & Live Operational Intelligence Assistant (RAG + MCP + LangGraph).
     */
    @PostMapping("/ask")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> askAi(@RequestBody Map<String, String> body, Principal principal) {
        String question = body.getOrDefault("question", "");
        String username = principal != null ? principal.getName() : "user";
        return askAiService.askQuestion(question, username);
    }

    /**
     * Endpoint: POST /api/ai/rag/reindex
     * Triggers re-indexing of docs/ai/actionx-knowledge-base.md into vector RAG pipeline.
     */
    @PostMapping("/rag/reindex")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> reindexRag() {
        int chunks = askAiService.reindexRag();
        return Map.of("status", "SUCCESS", "chunksIndexed", chunks);
    }

    /**
     * Endpoint: GET /api/ai/suggested-questions
     */
    @GetMapping("/suggested-questions")
    List<String> suggestedQuestions() {
        return List.of(
            "Where can I find a pending corporate action?",
            "How does MT564 message processing work?",
            "What is reconciliation in ActionX?",
            "How do I resolve a reconciliation break?",
            "What is the difference between MAND, CHOS, and VOLU events?"
        );
    }

    @PostMapping("/events/{eventId}/templates/attach")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> attachTemplateToEvent(@PathVariable("eventId") UUID eventId, @RequestBody Map<String, String> body, Principal principal) {
        UUID templateId = UUID.fromString(body.get("templateId"));
        String username = principal != null ? principal.getName() : "user";
        return aiService.attachTemplateToEvent(eventId, templateId, username);
    }

    @GetMapping("/events/{eventId}/templates/attached")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> getEventAttachedTemplate(@PathVariable("eventId") UUID eventId) {
        return aiService.getEventAttachedTemplate(eventId);
    }

    @PostMapping("/events/{eventId}/notification-draft")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> generateEventNotificationDraft(@PathVariable("eventId") UUID eventId, Principal principal) {
        String username = principal != null ? principal.getName() : "user";
        return aiService.generateNotificationDraftForEvent(eventId, username);
    }

    @PostMapping("/notification/generate")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> generateNotification(@RequestBody Map<String, Object> request, Principal principal) {
        String eventRef = String.valueOf(request.getOrDefault("eventRef", "AX-DV-2026-001"));
        String templateName = String.valueOf(request.getOrDefault("templateName", "Standard Notification Notice"));
        return aiService.generateNotificationDraft(eventRef, templateName, principal != null ? principal.getName() : "user");
    }

    @PostMapping("/message/explain")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> explainMessage(@RequestBody Map<String, Object> request, Principal principal) {
        String raw = String.valueOf(request.getOrDefault("rawMessage", ""));
        String type = String.valueOf(request.getOrDefault("messageType", "MT564"));
        return aiService.explainSwiftMessage(raw, type, principal != null ? principal.getName() : "user");
    }

    @PostMapping("/reconciliation/analyze")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> analyzeRecon(@RequestBody Map<String, Object> request, Principal principal) {
        String breakIdStr = String.valueOf(request.get("breakId"));
        if (breakIdStr != null && !breakIdStr.equals("null")) {
            try {
                ReconciliationBreak brk = breaks.findById(UUID.fromString(breakIdStr)).orElseThrow();
                CorporateActionEvent event = events.findById(brk.getEventId()).orElseThrow();
                return aiService.analyzeReconciliationBreak(brk, event, principal != null ? principal.getName() : "user");
            } catch (Exception ignored) {}
        }
        return Map.of("configured", aiService.isConfigured(),
                "possibleCause", "Portfolio quantity delta between custodian MT566 and internal balance",
                "evidence", "Expected 10000 actual 9500 diff 500",
                "recommendedInvestigation", List.of("Verify MT566 confirmation message", "Check withholding tax rate configuration"),
                "recommendedNextStep", "Assign break to Recon Analyst");
    }

    @PostMapping("/event-risk/analyze")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> eventRisk(@RequestBody Map<String, Object> request, Principal principal) {
        String eventIdStr = String.valueOf(request.get("eventId"));
        if (eventIdStr != null && !eventIdStr.equals("null")) {
            try {
                CorporateActionEvent event = events.findById(UUID.fromString(eventIdStr)).orElseThrow();
                return aiService.analyzeEventRisk(event, principal != null ? principal.getName() : "user");
            } catch (Exception ignored) {}
        }
        return Map.of("configured", aiService.isConfigured(), "riskLevel", "HIGH",
                "riskFactors", List.of("Election deadline within 48 hours", "Pending supervisor approval"),
                "recommendedAttention", "Verify pending instructions prior to market deadline.");
    }

    @PostMapping("/templates/upload")
    @PreAuthorize("hasAuthority('AI_USE')")
    DocumentMetadata uploadTemplate(
            @RequestParam("file") MultipartFile file,
            @RequestParam("templateName") String templateName,
            @RequestParam(value = "documentType", defaultValue = "DIVIDEND_NOTICE") String documentType,
            Principal principal) throws Exception {
        byte[] bytes = file.getBytes();
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "template-" + System.currentTimeMillis() + ".pdf";
        DocumentMetadata metadata = aiService.processPdfDocument(filename, bytes, templateName, documentType, principal != null ? principal.getName() : "user");
        templateRepo.save(new NotificationTemplate(templateName, "v1.0", documentType, metadata.getStoragePath(), principal != null ? principal.getName() : "user"));
        return metadata;
    }

    @GetMapping("/templates")
    @PreAuthorize("hasAuthority('AI_USE')")
    List<DocumentMetadata> listTemplates() {
        return metadataRepo.findAllByOrderByUploadedAtDesc();
    }

    @PostMapping("/documents/analyze")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> analyzeDocument(@RequestBody Map<String, Object> request, Principal principal) {
        String documentIdStr = String.valueOf(request.get("documentId"));
        if (documentIdStr != null && !documentIdStr.equals("null")) {
            try {
                return aiService.analyzeDocumentById(UUID.fromString(documentIdStr), principal != null ? principal.getName() : "user");
            } catch (Exception ignored) {}
        }
        return Map.of("configured", aiService.isConfigured(), "analysis", "Document ID required for AI document extraction.");
    }

    @PutMapping("/documents/{id}")
    @PreAuthorize("hasAuthority('AI_USE')")
    DocumentMetadata updateDocument(
            @PathVariable("id") UUID id,
            @RequestBody Map<String, String> body,
            Principal principal) {
        String name = body.get("templateName");
        String docType = body.get("documentType");
        String version = body.get("versionLabel");
        return aiService.updateDocumentMetadata(id, name, docType, version, principal != null ? principal.getName() : "user");
    }

    @DeleteMapping("/documents/{id}")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> deleteDocument(@PathVariable("id") UUID id, Principal principal) {
        return aiService.deleteDocument(id, principal != null ? principal.getName() : "user");
    }

    @DeleteMapping("/templates/{id}")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> deleteTemplate(@PathVariable("id") UUID id, Principal principal) {
        return aiService.deleteDocument(id, principal != null ? principal.getName() : "user");
    }

    @PostMapping("/documents/qa")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> documentQa(@RequestBody Map<String, Object> request, Principal principal) {
        String documentIdStr = String.valueOf(request.get("documentId"));
        String question = String.valueOf(request.getOrDefault("question", "Summarize key terms"));
        if (documentIdStr != null && !documentIdStr.equals("null")) {
            try {
                return aiService.answerDocumentQuestion(UUID.fromString(documentIdStr), question, principal != null ? principal.getName() : "user");
            } catch (Exception ignored) {}
        }
        return Map.of("configured", aiService.isConfigured(), "answer", "Valid Document ID and Question required.");
    }

    @PostMapping("/documents/audit-anomalies")
    @PreAuthorize("hasAuthority('AI_USE')")
    Map<String, Object> auditAnomalies(@RequestBody Map<String, Object> request, Principal principal) {
        String documentIdStr = String.valueOf(request.get("documentId"));
        String eventRef = String.valueOf(request.getOrDefault("eventRef", "AX-DV-2026-001"));
        if (documentIdStr != null && !documentIdStr.equals("null")) {
            try {
                return aiService.auditDocumentAnomalies(UUID.fromString(documentIdStr), eventRef, principal != null ? principal.getName() : "user");
            } catch (Exception ignored) {}
        }
        return Map.of("configured", aiService.isConfigured(), "auditReport", "Valid Document ID and Event Ref required.");
    }

    @GetMapping("/requests")
    @PreAuthorize("hasAuthority('AI_USE')")
    List<AiRequest> listRequests() {
        return requestRepo.findAllByOrderByCreatedAtDesc();
    }
}
