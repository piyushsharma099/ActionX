package com.actionx.ai.service;

import com.actionx.ai.agent.ActionXAgentOrchestrator;
import com.actionx.ai.rag.RagService;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Enterprise Service for "Ask AI" integrating RAG, MCP, and LangGraph Agent Orchestration.
 * 
 * ARCHITECTURAL DESIGN:
 * - RAG: Retrieves documented ActionX product knowledge from docs/ai/actionx-knowledge-base.md via RagService.
 * - MCP: Invokes ActionX live database tools with Spring Security RBAC enforcement via ActionXMcpToolService.
 * - LangGraph Orchestration: ActionXAgentOrchestrator combines live data, knowledge context, and LLM reasoning.
 */
@Service
public class AskAiService {
    private static final Logger log = LoggerFactory.getLogger(AskAiService.class);

    private final ActionXAgentOrchestrator agentOrchestrator;
    private final RagService ragService;

    public AskAiService(ActionXAgentOrchestrator agentOrchestrator, RagService ragService) {
        this.agentOrchestrator = agentOrchestrator;
        this.ragService = ragService;
    }

    public Map<String, Object> askQuestion(String question, String username) {
        return agentOrchestrator.executeAgentWorkflow(question, username);
    }

    public int reindexRag() {
        return ragService.reindexKnowledgeBase();
    }
}
