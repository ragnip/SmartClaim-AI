package com.smartclaim.aireview.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartclaim.aireview.config.AiProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;

import java.util.List;
import java.util.Map;

/** Calls Claude's Messages API. Selected when smartclaim.ai.provider=anthropic. */
@Component("anthropic")
public class AnthropicAiClient extends AbstractLlmAiClient {

    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final WebClient webClient;
    private final AiProperties properties;

    public AnthropicAiClient(@Qualifier("plainWebClientBuilder") WebClient.Builder builder,
                              AiProperties properties, ObjectMapper objectMapper) {
        super(objectMapper);
        this.webClient = builder.build();
        this.properties = properties;
    }

    @Override
    public AiAnalysisResult analyze(AiAnalysisRequest request) {
        Map<String, Object> body = Map.of(
                "model", properties.getAnthropicModel(),
                "max_tokens", 1024,
                "system", AiPrompts.SYSTEM_PROMPT,
                "messages", List.of(Map.of("role", "user", "content", AiPrompts.buildUserMessage(request)))
        );

        AnthropicResponse response;
        try {
            response = webClient.post()
                    .uri(API_URL)
                    .header("x-api-key", properties.getAnthropicApiKey())
                    .header("anthropic-version", ANTHROPIC_VERSION)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(AnthropicResponse.class)
                    .block();
        } catch (WebClientException e) {
            throw new InvalidAiResponseException("Call to Anthropic API failed: " + e.getMessage(), e);
        }

        if (response == null || response.content() == null || response.content().isEmpty()) {
            throw new InvalidAiResponseException("Anthropic API returned no content blocks");
        }

        return parseResponse(response.content().get(0).text());
    }

    private record AnthropicResponse(List<ContentBlock> content) {
    }

    private record ContentBlock(String type, String text) {
    }
}
