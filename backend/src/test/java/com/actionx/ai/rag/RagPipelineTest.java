package com.actionx.ai.rag;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class RagPipelineTest {

    @Test
    public void testKnowledgeBaseChunkingAndRetrieval() {
        RagService ragService = new RagService();
        int chunkCount = ragService.reindexKnowledgeBase();

        Assertions.assertTrue(chunkCount > 0, "RAG Knowledge Base should index at least 1 section chunk");

        List<DocumentChunk> chunks = ragService.retrieveRelevantChunks("reconciliation break", 3);
        Assertions.assertNotNull(chunks);
        Assertions.assertFalse(chunks.isEmpty());

        DocumentChunk first = chunks.get(0);
        Assertions.assertNotNull(first.getSectionTitle());
        Assertions.assertNotNull(first.getContent());
    }

    @Test
    public void testFallbackOverviewChunk() {
        RagService ragService = new RagService();
        List<DocumentChunk> chunks = ragService.retrieveRelevantChunks("unknown_random_query_xyz", 3);

        Assertions.assertNotNull(chunks);
        Assertions.assertFalse(chunks.isEmpty());
    }
}
