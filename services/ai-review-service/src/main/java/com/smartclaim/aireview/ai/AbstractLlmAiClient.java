package com.smartclaim.aireview.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Shared "extract JSON out of a chat completion, then parse+validate it" logic for real LLM providers. */
abstract class AbstractLlmAiClient implements AiClient {

    private final ObjectMapper objectMapper;

    protected AbstractLlmAiClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** Defends against models that ignore the "no markdown fences, no prose" instruction. */
    protected AiAnalysisResult parseResponse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            throw new InvalidAiResponseException("AI provider returned an empty response");
        }

        int start = rawText.indexOf('{');
        int end = rawText.lastIndexOf('}');
        if (start == -1 || end == -1 || end < start) {
            throw new InvalidAiResponseException("AI response did not contain a JSON object: " + rawText);
        }
        String json = rawText.substring(start, end + 1);

        try {
            return objectMapper.readValue(json, AiAnalysisResult.class);
        } catch (JsonProcessingException e) {
            throw new InvalidAiResponseException("Could not parse AI response against the expected JSON schema: " + e.getMessage(), e);
        }
    }
}
