package com.actionx.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GeminiClient {
    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${actionx.ai.gemini-api-key:${GEMINI_API_KEY:}}")
    private String apiKey;

    @Value("${actionx.ai.model:gemini-1.5-flash}")
    private String configuredModel;

    private static final List<String> FALLBACK_MODELS = List.of(
        "gemini-1.5-flash",
        "gemini-1.5-flash-latest",
        "gemini-1.5-pro",
        "gemini-1.5-pro-latest",
        "gemini-2.0-flash-exp",
        "gemini-pro"
    );

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank() && !apiKey.contains("replace-with");
    }

    public String generateContent(String prompt) {
        if (!isConfigured()) {
            return null;
        }

        List<String> candidates = new java.util.ArrayList<>();
        if (configuredModel != null && !configuredModel.isBlank()) {
            candidates.add(configuredModel);
        }
        for (String m : FALLBACK_MODELS) {
            if (!candidates.contains(m)) {
                candidates.add(m);
            }
        }

        for (String modelName : candidates) {
            String result = callModel(modelName, prompt);
            if (result != null && !result.isBlank()) {
                return result;
            }
        }
        log.warn("All Gemini model candidates exhausted for request.");
        return null;
    }

    private String callModel(String targetModel, String prompt) {
        try {
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + targetModel + ":generateContent?key=" + apiKey;
            Map<String, Object> payload = Map.of(
                "contents", List.of(
                    Map.of("parts", List.of(Map.of("text", prompt)))
                )
            );
            String jsonBody = mapper.writeValueAsString(payload);

            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .timeout(Duration.ofSeconds(20))
                .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode root = mapper.readTree(resp.body());
                JsonNode candidateList = root.path("candidates");
                if (candidateList.isArray() && candidateList.size() > 0) {
                    JsonNode parts = candidateList.get(0).path("content").path("parts");
                    if (parts.isArray() && parts.size() > 0) {
                        return parts.get(0).path("text").asText();
                    }
                }
            } else {
                log.warn("Gemini API ({}) HTTP {}: Failover to next candidate model", targetModel, resp.statusCode());
            }
        } catch (Exception e) {
            log.error("Gemini API call error for {}: {}", targetModel, e.getMessage());
        }
        return null;
    }
}
