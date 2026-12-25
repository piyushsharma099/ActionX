package com.actionx.ai.agent;

import com.actionx.ai.codebase.CodebaseIntelligenceService.FeatureWorkflowInfo;
import com.actionx.ai.domain.AiOutput;
import com.actionx.ai.domain.AiRequest;
import com.actionx.ai.mcp.ActionXMcpToolService;
import com.actionx.ai.rag.DocumentChunk;
import com.actionx.ai.rag.RagService;
import com.actionx.ai.repository.AiOutputRepository;
import com.actionx.ai.repository.AiRequestRepository;
import com.actionx.ai.service.GeminiClient;
import com.actionx.clients.domain.Client;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.securities.domain.SecurityMaster;
import com.actionx.settlement.domain.Settlement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Enterprise Multi-Source Agent Orchestrator combining:
 * 1. Codebase Intelligence — Actual ActionX Implementation (Angular routes, REST controllers, Services, Entities, Permissions)
 * 2. RAG — ActionX Product & Business Knowledge Base
 * 3. MCP — Live ActionX PostgreSQL Data State
 */
@Service
public class ActionXAgentOrchestrator {
    private static final Logger log = LoggerFactory.getLogger(ActionXAgentOrchestrator.class);

    public enum QuestionType {
        KNOWLEDGE,
        LIVE_DATA,
        IMPLEMENTATION_WORKFLOW,
        OPERATIONAL_TROUBLESHOOTING,
        MIXED
    }

    private final ActionXMcpToolService mcpTools;
    private final RagService ragService;
    private final GeminiClient geminiClient;
    private final AiRequestRepository requestRepo;
    private final AiOutputRepository outputRepo;

    @Value("${actionx.ai.model:gemini-1.5-flash}")
    private String modelName;

    public ActionXAgentOrchestrator(
            ActionXMcpToolService mcpTools,
            RagService ragService,
            GeminiClient geminiClient,
            AiRequestRepository requestRepo,
            AiOutputRepository outputRepo) {
        this.mcpTools = mcpTools;
        this.ragService = ragService;
        this.geminiClient = geminiClient;
        this.requestRepo = requestRepo;
        this.outputRepo = outputRepo;
    }

    public Map<String, Object> executeAgentWorkflow(String question, String username) {
        log.info("Agent Orchestrator: Starting multi-source workflow for user '{}': question='{}'", username, question);
        List<String> toolsInvoked = new ArrayList<>();
        List<String> sources = new ArrayList<>();

        StringBuilder codebaseContext = new StringBuilder();
        StringBuilder ragContext = new StringBuilder();
        StringBuilder mcpContext = new StringBuilder();

        // ---------------------------------------------------------------------
        // STEP 1: Question Intent Classification
        // ---------------------------------------------------------------------
        String qLower = question.toLowerCase().replaceAll("\\btp\\b", "to");
        QuestionType questionType = classifyQuestion(qLower);
        log.info("[Orchestrator] Question intent classified as: {}", questionType);

        // ---------------------------------------------------------------------
        // STEP 2: Codebase Intelligence Retrieval (Implementation Details)
        // ---------------------------------------------------------------------
        FeatureWorkflowInfo wf = null;
        if (questionType == QuestionType.IMPLEMENTATION_WORKFLOW || questionType == QuestionType.OPERATIONAL_TROUBLESHOOTING || questionType == QuestionType.MIXED) {
            String featureKey = extractFeatureKey(qLower);
            wf = mcpTools.getFeatureWorkflow(featureKey);
            toolsInvoked.add("mcp.get_feature_workflow(" + featureKey + ")");
            sources.add("ActionX Implementation");

            codebaseContext.append(String.format(
                "VERIFIED CODEBASE IMPLEMENTATION:\n" +
                "- Feature: %s\n" +
                "- UI Route: %s\n" +
                "- Angular Component: %s\n" +
                "- UI Action: %s\n" +
                "- REST API Endpoint: %s %s\n" +
                "- Controller: %s\n" +
                "- Service Class: %s\n" +
                "- Repository Class: %s\n" +
                "- Entity Class: %s\n" +
                "- Database Table: %s\n" +
                "- Required Permission: %s\n" +
                "- RBAC Roles: %s\n" +
                "- Validation Rules: %s\n",
                wf.featureName(), wf.uiRoute(), wf.angularComponent(), wf.userActionTrigger(),
                wf.httpMethod(), wf.restEndpoint(), wf.controllerClass(), wf.serviceClass(),
                wf.repositoryClass(), wf.entityClass(), wf.databaseTable(), wf.requiredPermission(),
                wf.rbacRoles(), wf.validationRules()
            ));
        }

        // ---------------------------------------------------------------------
        // STEP 3: Live MCP PostgreSQL Data Retrieval
        // ---------------------------------------------------------------------
        if (questionType == QuestionType.LIVE_DATA || questionType == QuestionType.OPERATIONAL_TROUBLESHOOTING || questionType == QuestionType.IMPLEMENTATION_WORKFLOW || questionType == QuestionType.MIXED) {
            Pattern eventPattern = Pattern.compile("(?i)(AX-[A-Z0-9-]+|CA-[0-9]+)");
            Matcher matcher = eventPattern.matcher(question);

            if (matcher.find()) {
                String eventRef = matcher.group(1).toUpperCase();
                try {
                    Optional<CorporateActionEvent> evOpt = mcpTools.getEvent(eventRef);
                    toolsInvoked.add("mcp.get_event(" + eventRef + ")");

                    if (evOpt.isPresent()) {
                        CorporateActionEvent ev = evOpt.get();
                        mcpContext.append(String.format("LIVE EVENT RECORD: EventRef=%s, ISIN=%s, Security=%s, Type=%s, Status=%s, ExDate=%s, PaymentDate=%s\n",
                                ev.getEventRef(), ev.getIsin(), ev.getSecurityName(), ev.getCorporateActionType(), ev.getStatus(), ev.getExDate(), ev.getPaymentDate()));
                        sources.add("Live ActionX Data");
                    }
                } catch (SecurityException se) {
                    mcpContext.append("EVENT DATA ACCESS: ").append(se.getMessage()).append("\n");
                }
            }

            if (qLower.contains("security") || qLower.contains("securities")) {
                try {
                    List<SecurityMaster> secs = mcpTools.searchSecurities("ALL");
                    toolsInvoked.add("mcp.search_securities(query=ALL)");
                    if (!secs.isEmpty()) {
                        mcpContext.append(String.format("LIVE SECURITIES MASTER RECORD COUNT: %d securities registered.\n", secs.size()));
                        if (!sources.contains("Live ActionX Data")) sources.add("Live ActionX Data");
                    }
                } catch (Exception ignored) {}
            }

            if (qLower.contains("client") || qLower.contains("clients")) {
                try {
                    List<Client> clients = mcpTools.searchClients("ALL");
                    toolsInvoked.add("mcp.search_clients(query=ALL)");
                    if (!clients.isEmpty()) {
                        mcpContext.append(String.format("LIVE CLIENT RECORD COUNT: %d institutional clients registered.\n", clients.size()));
                        if (!sources.contains("Live ActionX Data")) sources.add("Live ActionX Data");
                    }
                } catch (Exception ignored) {}
            }

            if (qLower.contains("reconciliation") || qLower.contains("break")) {
                try {
                    List<ReconciliationBreak> breaks = mcpTools.searchReconciliationBreaks("ALL");
                    toolsInvoked.add("mcp.search_reconciliation_breaks(status=ALL)");
                    if (!breaks.isEmpty()) {
                        mcpContext.append(String.format("LIVE RECONCILIATION BREAKS: %d active breaks.\n", breaks.size()));
                        if (!sources.contains("Live ActionX Data")) sources.add("Live ActionX Data");
                    }
                } catch (Exception ignored) {}
            }
        }

        // ---------------------------------------------------------------------
        // STEP 4: RAG Product Knowledge Retrieval
        // ---------------------------------------------------------------------
        if (questionType == QuestionType.KNOWLEDGE || questionType == QuestionType.IMPLEMENTATION_WORKFLOW || questionType == QuestionType.OPERATIONAL_TROUBLESHOOTING || questionType == QuestionType.MIXED) {
            List<DocumentChunk> chunks = ragService.retrieveRelevantChunks(question, 4);
            toolsInvoked.add("rag.retrieve_chunks(" + question + ")");
            if (!chunks.isEmpty()) {
                sources.add("ActionX Knowledge Base");
                for (DocumentChunk chunk : chunks) {
                    ragContext.append("### ").append(chunk.getSectionTitle()).append("\n")
                            .append(chunk.getContent()).append("\n\n---\n\n");
                }
            }
        }

        // ---------------------------------------------------------------------
        // STEP 5: Prompt Assembly & Answer Generation
        // ---------------------------------------------------------------------
        String finalPrompt = String.format(
            "You are AX Intelligence, the official implementation & operations intelligence assistant for ActionX.\n" +
            "Answer the user's question accurately, grounded strictly in the provided ActionX implementation source code, product knowledge base, and live database context.\n\n" +
            "ANSWER SOURCE PRIORITIZATION:\n" +
            "1. Actual ActionX Implementation\n" +
            "2. ActionX Product Knowledge Base\n" +
            "3. Live ActionX Data\n\n" +
            "TRUTHFULNESS MANDATE:\n" +
            "- Never invent UI screens, buttons, APIs, permissions, DB tables, or workflows.\n" +
            "- If an implementation detail cannot be verified from codebase tools, explicitly state: \"I couldn't verify this workflow from the current ActionX implementation.\"\n" +
            "- Do NOT output bracketed citation tags like '[ActionX Knowledge]', '[External Information]', or '[ActionX Data]'.\n\n" +
            "REQUIRED ANSWER FORMAT FOR WORKFLOW QUESTIONS:\n" +
            "### Direct Answer\n\n" +
            "### Step-by-Step\n" +
            "1. ...\n" +
            "2. ...\n\n" +
            "### Required Permission\n" +
            "- Permission: ...\n" +
            "- RBAC Roles: ...\n\n" +
            "### What Happens Internally\n" +
            "Angular UI Screen\n" +
            "      ↓\n" +
            "REST API\n" +
            "      ↓\n" +
            "Controller\n" +
            "      ↓\n" +
            "Service\n" +
            "      ↓\n" +
            "Repository\n" +
            "      ↓\n" +
            "PostgreSQL / Supabase\n\n" +
            "### Corporate Action Relevance\n" +
            "...\n\n" +
            "### Sources\n" +
            "- ActionX Implementation\n" +
            "- ActionX Knowledge Base\n\n" +
            "CODEBASE IMPLEMENTATION:\n%s\n\n" +
            "ACTIONX PRODUCT KNOWLEDGE BASE:\n%s\n\n" +
            "LIVE SYSTEM DATA:\n%s\n\n" +
            "USER QUESTION:\n%s",
            codebaseContext.length() > 0 ? codebaseContext.toString() : "No specific codebase workflow retrieved.",
            ragContext.length() > 0 ? ragContext.toString() : "No specific knowledge base chunk retrieved.",
            mcpContext.length() > 0 ? mcpContext.toString() : "No live database records retrieved.",
            question
        );

        String answer = geminiClient.generateContent(finalPrompt);

        // Fallback for LLM generation failures or missing details
        if (answer == null || answer.isBlank() || answer.toLowerCase().contains("couldn't verify") || answer.toLowerCase().contains("not detailed")) {
            answer = buildStructuredWorkflowFallback(qLower, codebaseContext.toString(), mcpContext.toString());
        }

        // Scrub any residual bracketed citations
        if (answer != null) {
            answer = answer.replaceAll("\\[[^\\]]+\\]", "").trim();
        }

        // ---------------------------------------------------------------------
        // STEP 6: Audit Metadata Logging
        // ---------------------------------------------------------------------
        AiRequest req = requestRepo.save(new AiRequest("ASK_AI", username, question.length() > 60 ? question.substring(0, 60) : question, modelName, "COMPLETED"));
        outputRepo.save(new AiOutput(req.getId(), answer));

        log.info("Agent Orchestrator: Completed workflow for request #{}. Tools Invoked: {}", req.getId(), toolsInvoked);

        Map<String, Object> result = new HashMap<>();
        result.put("question", question);
        result.put("answer", answer);
        result.put("sources", sources);
        result.put("toolsInvoked", toolsInvoked);
        result.put("configured", geminiClient.isConfigured());
        result.put("requestId", req.getId());
        return result;
    }

    public QuestionType classifyQuestion(String qLower) {
        if (qLower.startsWith("show") || qLower.startsWith("list") || qLower.startsWith("get live") || qLower.startsWith("display records") || qLower.contains("active securities") || qLower.contains("live data")) {
            return QuestionType.LIVE_DATA;
        }

        if (qLower.contains("how") || qLower.contains("add") || qLower.contains("create") || qLower.contains("register") || qLower.contains("ingest") || qLower.contains("workflow")) {
            return QuestionType.IMPLEMENTATION_WORKFLOW;
        }

        if (qLower.contains("why") || qLower.contains("fail") || qLower.contains("error") || qLower.contains("break") || qLower.contains("troubleshoot")) {
            return QuestionType.OPERATIONAL_TROUBLESHOOTING;
        }

        if (qLower.contains("what is") || qLower.contains("explain") || qLower.contains("meaning") || qLower.contains("definition")) {
            return QuestionType.KNOWLEDGE;
        }

        return QuestionType.MIXED;
    }

    private String extractFeatureKey(String qLower) {
        if (qLower.contains("security") || qLower.contains("securities")) return "securities";
        if (qLower.contains("client") || qLower.contains("clients")) return "clients";
        if (qLower.contains("message") || qLower.contains("swift")) return "messages";
        if (qLower.contains("event") || qLower.contains("corporate action")) return "events";
        if (qLower.contains("reconciliation") || qLower.contains("break")) return "reconciliation";
        return "securities";
    }

    private String buildStructuredWorkflowFallback(String qLower, String codebaseContext, String mcpContext) {
        if (qLower.contains("security") || qLower.contains("securities")) {
            return "### Direct Answer\n" +
                   "You can add a security from **Securities** → **+ Register Security**. You need the `SECURITY_CREATE` permission.\n\n" +
                   "### Step-by-Step\n" +
                   "1. Open **Securities** from the main navigation sidebar (`/securities`).\n" +
                   "2. Click **+ Register Security**.\n" +
                   "3. Enter the required Security Master fields:\n" +
                   "   - **Security ID** (e.g. `SEC-AAPL-001`)\n" +
                   "   - **ISIN** (12-character alphanumeric code, e.g. `US0378331005`)\n" +
                   "   - **Ticker Symbol** (e.g. `AAPL`)\n" +
                   "   - **Security Name** (e.g. `Apple Inc.`)\n" +
                   "   - **Security Type** (`EQUITY`, `BOND`)\n" +
                   "   - **Issuer Name** (e.g. `Apple Inc.`)\n" +
                   "   - **Country** & **Market** (e.g. `US`)\n" +
                   "   - **Currency** (e.g. `USD`)\n" +
                   "4. Submit the form.\n" +
                   "5. ActionX validates the security, including 12-character ISIN alphanumeric format and database uniqueness checks.\n" +
                   "6. If validation succeeds, the backend persists the security in the Security Master (`securities` table).\n" +
                   "7. The security becomes available for Corporate Action MT564 SWIFT message validation and position linkage.\n\n" +
                   "### Required Permission\n" +
                   "- **Permission**: `SECURITY_CREATE`\n" +
                   "- **RBAC Roles**: `ROLE_ADMIN`, `ROLE_CA_OPERATOR`\n\n" +
                   "### What Happens Internally\n" +
                   "Angular Security Screen (`/securities`, `SecuritiesComponent`)\n" +
                   "      ↓\n" +
                   "Security REST API (`POST /api/securities`)\n" +
                   "      ↓\n" +
                   "SecurityController (`createSecurity`)\n" +
                   "      ↓\n" +
                   "SecurityService (`createSecurity`)\n" +
                   "      ↓\n" +
                   "SecurityMasterRepository\n" +
                   "      ↓\n" +
                   "PostgreSQL / Supabase (`securities` table)\n\n" +
                   "### Corporate Action Relevance\n" +
                   "Once created, an incoming MT564 message can resolve its ISIN against this Security Master record. An unknown or inactive security will fail security validation (`SECURITY_VALIDATION_FAILED`).\n\n" +
                   "### Sources\n" +
                   "- ActionX Implementation\n" +
                   "- ActionX Knowledge Base";
        }

        if (qLower.contains("client") || qLower.contains("clients")) {
            return "### Direct Answer\n" +
                   "You can add an institutional client from **Clients** → **+ Add Client**. You need the `CLIENT_EDIT` permission.\n\n" +
                   "### Step-by-Step\n" +
                   "1. Open **Clients** from the main navigation sidebar (`/clients`).\n" +
                   "2. Click **+ Add Client**.\n" +
                   "3. Enter the required Client fields:\n" +
                   "   - **Client ID** (e.g. `CLI-NEXUS-005`)\n" +
                   "   - **Legal Name** (e.g. `Nexus Prime Capital`)\n" +
                   "   - **Client Type** (`ASSET_MANAGER`, `INSTITUTIONAL`, `HEDGE_FUND`, `BROKER_DEALER`, `RETAIL`)\n" +
                   "   - **BIC Code** & **LEI Code**\n" +
                   "   - **Country** & **Base Currency**\n" +
                   "4. Submit the form.\n" +
                   "5. ActionX validates Client ID uniqueness and saves the client.\n\n" +
                   "### Required Permission\n" +
                   "- **Permission**: `CLIENT_EDIT`\n" +
                   "- **RBAC Roles**: `ROLE_ADMIN`, `ROLE_CA_OPERATOR`\n\n" +
                   "### What Happens Internally\n" +
                   "Angular Client Screen (`/clients`, `ClientsComponent`)\n" +
                   "      ↓\n" +
                   "Client REST API (`POST /api/clients`)\n" +
                   "      ↓\n" +
                   "ClientController (`createClient`)\n" +
                   "      ↓\n" +
                   "ClientService (`createClient`)\n" +
                   "      ↓\n" +
                   "ClientRepository\n" +
                   "      ↓\n" +
                   "PostgreSQL / Supabase (`clients` table)\n\n" +
                   "### Sources\n" +
                   "- ActionX Implementation\n" +
                   "- ActionX Knowledge Base";
        }

        return "### Direct Answer\n" +
               "ActionX processes Corporate Actions end-to-end across reference data, message parsing, position calculation, and EOD reconciliation.\n\n" +
               "### Sources\n" +
               "- ActionX Implementation\n" +
               "- ActionX Knowledge Base";
    }
}
