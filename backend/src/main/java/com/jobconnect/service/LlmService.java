package com.jobconnect.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobconnect.config.AppProperties;
import com.jobconnect.dto.AtsDtos.AiTextResponse;
import com.jobconnect.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class LlmService {

    private static final Logger log = LoggerFactory.getLogger(LlmService.class);

    private final AppProperties props;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public LlmService(AppProperties props, ObjectMapper objectMapper) {
        this.props = props;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder().build();
    }

    public boolean isConfigured() {
        return hasText(props.llm().geminiApiKey()) || hasText(props.llm().openaiApiKey());
    }

    public AiTextResponse generate(String systemPrompt, String userPrompt) {
        if (hasText(props.llm().geminiApiKey())) {
            return callGemini(systemPrompt, userPrompt);
        }
        if (hasText(props.llm().openaiApiKey())) {
            return callOpenAiCompatible(systemPrompt, userPrompt);
        }
        throw ApiException.serviceUnavailable(
                "AI features require GEMINI_API_KEY or OPENAI_API_KEY configured in your environment variables."
        );
    }

    private AiTextResponse callGemini(String systemPrompt, String userPrompt) {
        String model = hasText(props.llm().geminiModel()) ? props.llm().geminiModel() : "gemini-2.0-flash";
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + props.llm().geminiApiKey().trim();

        Map<String, Object> body = Map.of(
                "system_instruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("parts", List.of(Map.of("text", userPrompt)))),
                "generationConfig", Map.of("temperature", 0.6, "maxOutputTokens", 1200)
        );

        try {
            String raw = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
            if (text.isBlank()) {
                throw ApiException.serviceUnavailable("AI provider returned an empty response.");
            }
            return new AiTextResponse("gemini:" + model, text.trim());
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Gemini API error: {}", e.getMessage());
            throw ApiException.serviceUnavailable("Failed to reach Gemini AI service. Please verify GEMINI_API_KEY.");
        }
    }

    private AiTextResponse callOpenAiCompatible(String systemPrompt, String userPrompt) {
        String baseUrl = hasText(props.llm().openaiBaseUrl())
                ? props.llm().openaiBaseUrl().replaceAll("/+$", "")
                : "https://api.openai.com/v1";
        String model = hasText(props.llm().openaiModel()) ? props.llm().openaiModel() : "gpt-4o-mini";

        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.6,
                "max_tokens", 1200,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        try {
            String raw = restClient.post()
                    .uri(baseUrl + "/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + props.llm().openaiApiKey().trim())
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            String text = root.path("choices").path(0).path("message").path("content").asText("");
            if (text.isBlank()) {
                throw ApiException.serviceUnavailable("AI provider returned an empty response.");
            }
            return new AiTextResponse("openai:" + model, text.trim());
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("OpenAI API error: {}", e.getMessage());
            throw ApiException.serviceUnavailable("Failed to reach AI provider. Please verify OPENAI_API_KEY.");
        }
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
