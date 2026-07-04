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

/** Calls OpenAI's Chat Completions API with response_format=json_object. Selected when smartclaim.ai.provider=openai. */
@Component("openai")
public class OpenAiAiClient extends AbstractLlmAiClient {

    private static final String API_URL = "https://api.openai.com/v1/chat/completions";

    private final WebClient webClient;
    private final AiProperties properties;

    public OpenAiAiClient(@Qualifier("plainWebClientBuilder") WebClient.Builder builder,
                           AiProperties properties, ObjectMapper objectMapper) {
        super(objectMapper);
        this.webClient = builder.build();
        this.properties = properties;
    }

    @Override
    public AiAnalysisResult analyze(AiAnalysisRequest request) {
        Map<String, Object> body = Map.of(
                "model", properties.getOpenaiModel(),
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", AiPrompts.SYSTEM_PROMPT),
                        Map.of("role", "user", "content", AiPrompts.buildUserMessage(request))
                )
        );

        ChatCompletionResponse response;
        try {
            response = webClient.post()
                    .uri(API_URL)
                    .header("Authorization", "Bearer " + properties.getOpenaiApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(ChatCompletionResponse.class)
                    .block();
        } catch (WebClientException e) {
            throw new InvalidAiResponseException("Call to OpenAI API failed: " + e.getMessage(), e);
        }

        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new InvalidAiResponseException("OpenAI API returned no choices");
        }

        return parseResponse(response.choices().get(0).message().content());
    }

    private record ChatCompletionResponse(List<Choice> choices) {
    }

    private record Choice(ChatMessage message) {
    }

    private record ChatMessage(String role, String content) {
    }
}
