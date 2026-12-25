package com.actionx.ai.agent;

import com.actionx.ai.agent.ActionXAgentOrchestrator.QuestionType;
import com.actionx.ai.mcp.ActionXMcpToolService;
import com.actionx.ai.rag.RagService;
import com.actionx.ai.repository.AiOutputRepository;
import com.actionx.ai.repository.AiRequestRepository;
import com.actionx.ai.service.GeminiClient;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class QuestionRoutingTest {

    private ActionXAgentOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        ActionXMcpToolService mcpTools = Mockito.mock(ActionXMcpToolService.class);
        RagService ragService = Mockito.mock(RagService.class);
        GeminiClient geminiClient = Mockito.mock(GeminiClient.class);
        AiRequestRepository requestRepo = Mockito.mock(AiRequestRepository.class);
        AiOutputRepository outputRepo = Mockito.mock(AiOutputRepository.class);

        orchestrator = new ActionXAgentOrchestrator(mcpTools, ragService, geminiClient, requestRepo, outputRepo);
    }

    @Test
    void testQuestionClassification() {
        Assertions.assertEquals(
            QuestionType.IMPLEMENTATION_WORKFLOW,
            orchestrator.classifyQuestion("how to add security in this product")
        );

        Assertions.assertEquals(
            QuestionType.IMPLEMENTATION_WORKFLOW,
            orchestrator.classifyQuestion("how to create client in actionx")
        );

        Assertions.assertEquals(
            QuestionType.KNOWLEDGE,
            orchestrator.classifyQuestion("what is mt564?")
        );

        Assertions.assertEquals(
            QuestionType.LIVE_DATA,
            orchestrator.classifyQuestion("show active securities records")
        );

        Assertions.assertEquals(
            QuestionType.OPERATIONAL_TROUBLESHOOTING,
            orchestrator.classifyQuestion("why did this mt564 message fail?")
        );
    }
}
