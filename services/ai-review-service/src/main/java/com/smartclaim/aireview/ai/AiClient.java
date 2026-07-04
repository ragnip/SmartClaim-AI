package com.smartclaim.aireview.ai;

public interface AiClient {

    /** Throws InvalidAiResponseException if the provider is unreachable or returns something that fails schema validation. */
    AiAnalysisResult analyze(AiAnalysisRequest request);
}
