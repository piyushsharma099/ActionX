package com.actionx.ai.rag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * RAG (Retrieval-Augmented Generation) Service for ActionX.
 * 
 * ARCHITECTURAL DESIGN:
 * - RAG provides ActionX product, technical, and procedural domain knowledge loaded from docs/ai/actionx-knowledge-base.md.
 * - Auto-detects file modifications on docs/ai/actionx-knowledge-base.md and re-indexes on the fly.
 * - Multi-term scoring and keyword relevance retrieve relevant chunks on-demand.
 */
@Service
public class RagService {
    private static final Logger log = LoggerFactory.getLogger(RagService.class);
    private List<DocumentChunk> index = new ArrayList<>();
    private long lastIndexModifiedTime = 0L;

    public RagService() {
        reindexKnowledgeBase();
    }

    /**
     * Loads and indexes docs/ai/actionx-knowledge-base.md
     */
    public synchronized int reindexKnowledgeBase() {
        List<DocumentChunk> newIndex = new ArrayList<>();
        try {
            Path path = findKnowledgeBasePath();
            if (path != null && Files.exists(path)) {
                this.lastIndexModifiedTime = Files.getLastModifiedTime(path).toMillis();
                String fullText = Files.readString(path);
                String[] sections = fullText.split("\n(?=## )");
                
                int chunkSeq = 1;
                for (String sec : sections) {
                    if (sec.isBlank()) continue;
                    String title = extractTitle(sec);
                    String chunkId = "chunk-" + chunkSeq++;
                    newIndex.add(new DocumentChunk(chunkId, title, sec.trim(), path.getFileName().toString()));
                }
                this.index = newIndex;
                log.info("RAG Service: Successfully indexed {} chunks from {}", index.size(), path.toAbsolutePath());
            } else {
                log.warn("RAG Service: Could not locate knowledge base file docs/ai/actionx-knowledge-base.md");
            }
        } catch (IOException e) {
            log.error("RAG Service: Failed reading knowledge base file: {}", e.getMessage(), e);
        }
        return index.size();
    }

    /**
     * Retrieves top relevant knowledge chunks matching user query keywords and semantics.
     */
    public List<DocumentChunk> retrieveRelevantChunks(String query, int maxResults) {
        Path path = findKnowledgeBasePath();
        if (path != null && Files.exists(path)) {
            try {
                long currentMod = Files.getLastModifiedTime(path).toMillis();
                if (currentMod > this.lastIndexModifiedTime || index.isEmpty()) {
                    log.info("RAG Service: Knowledge base file updated. Auto re-indexing...");
                    reindexKnowledgeBase();
                }
            } catch (IOException ignored) {}
        }

        String qLower = query.toLowerCase();
        // Handle common typos like "tp" -> "to"
        String normalizedQuery = qLower.replaceAll("\\btp\\b", "to");
        String[] words = normalizedQuery.split("\\s+");
        
        record ScoredChunk(DocumentChunk chunk, int score) {}
        List<ScoredChunk> scoredList = new ArrayList<>();

        for (DocumentChunk chunk : index) {
            String contentLower = chunk.getContent().toLowerCase();
            String titleLower = chunk.getSectionTitle().toLowerCase();
            int score = 0;

            if (titleLower.contains(normalizedQuery)) score += 25;
            if (contentLower.contains(normalizedQuery)) score += 15;

            for (String word : words) {
                if (word.length() < 2) continue;
                if (titleLower.contains(word)) score += 5;
                if (contentLower.contains(word)) score += 2;
            }

            if (isKeywordMatch(normalizedQuery, contentLower)) {
                score += 10;
            }

            // Procedural boost for "how to", "add", "create", "register"
            if ((normalizedQuery.contains("how") || normalizedQuery.contains("add") || normalizedQuery.contains("create") || normalizedQuery.contains("register") || normalizedQuery.contains("step"))
                && (contentLower.contains("step-by-step") || contentLower.contains("how to add") || contentLower.contains("how to register"))) {
                score += 30;
            }

            if (score > 0) {
                scoredList.add(new ScoredChunk(chunk, score));
            }
        }

        scoredList.sort(Comparator.comparingInt(ScoredChunk::score).reversed());

        List<DocumentChunk> matches = new ArrayList<>();
        for (ScoredChunk sc : scoredList) {
            matches.add(sc.chunk());
            if (matches.size() >= maxResults) break;
        }

        // Fallback: If no direct keyword match, include top overview section & procedure section
        if (matches.isEmpty() && !index.isEmpty()) {
            matches.add(index.get(0));
            if (index.size() > 1) {
                matches.add(index.get(index.size() - 1));
            }
        }

        return matches;
    }

    public List<DocumentChunk> getAllChunks() {
        return new ArrayList<>(index);
    }

    private String extractTitle(String sectionText) {
        int firstLineEnd = sectionText.indexOf("\n");
        if (firstLineEnd > 0) {
            return sectionText.substring(0, firstLineEnd).replaceAll("[#*]", "").trim();
        }
        return "ActionX Product Knowledge";
    }

    private boolean isKeywordMatch(String query, String content) {
        List<String> keywords = Arrays.asList(
            "security", "securities", "isin", "ticker", "register", "add security",
            "client", "clients", "account", "accounts", "add client",
            "mt564", "mt565", "mt566", "mt567", "mt568", "reconciliation", "break",
            "entitlement", "settlement", "mand", "chos", "volu", "pending", "kafka",
            "elasticsearch", "pgvector", "supabase", "spring batch", "mcp", "rbac"
        );

        for (String kw : keywords) {
            if (query.contains(kw) && content.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    private Path findKnowledgeBasePath() {
        Path path1 = Paths.get("docs", "ai", "actionx-knowledge-base.md");
        if (Files.exists(path1)) return path1;

        Path path2 = Paths.get("..", "docs", "ai", "actionx-knowledge-base.md");
        if (Files.exists(path2)) return path2;

        return null;
    }
}
