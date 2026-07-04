package com.smartclaim.aireview.ai;

final class AiPrompts {

    static final String SYSTEM_PROMPT = """
            You are an insurance claims analysis assistant. Given a claim's description, category, \
            and amount, respond with ONLY a JSON object - no markdown fences, no prose before or \
            after it - matching exactly this schema:
            {
              "claimSummary": string (2-3 sentences summarizing the claim for a human adjuster),
              "claimCategory": string (your own classification of the claim type, e.g. Auto, Home, Health, Other),
              "fraudRiskScore": number between 0 and 1,
              "fraudRiskReason": string (1-2 sentences explaining the fraud risk score),
              "recommendedAction": string, one of: APPROVE_RECOMMENDED, MANUAL_REVIEW, ESCALATE_TO_SIU,
              "confidenceScore": number between 0 and 1 (your confidence in this analysis)
            }""";

    private AiPrompts() {
    }

    static String buildUserMessage(AiAnalysisRequest request) {
        return """
                Claim description: %s
                Category (as selected by the claimant): %s
                Claim amount: %s""".formatted(request.description(), request.categoryName(), request.claimAmount());
    }
}
