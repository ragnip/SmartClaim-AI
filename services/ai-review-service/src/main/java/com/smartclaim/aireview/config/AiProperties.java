package com.smartclaim.aireview.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/** Bound from smartclaim.ai.* - see config-repo/ai-review-service.yml. */
@ConfigurationProperties(prefix = "smartclaim.ai")
public class AiProperties {

    /** mock | anthropic | openai - "mock" needs no API key, see MockAiClient. */
    private String provider = "mock";
    private String anthropicApiKey;
    private String anthropicModel;
    private String openaiApiKey;
    private String openaiModel;
    private BigDecimal confidenceThreshold = new BigDecimal("0.65");
    private BigDecimal fraudRiskThreshold = new BigDecimal("0.70");

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getAnthropicApiKey() {
        return anthropicApiKey;
    }

    public void setAnthropicApiKey(String anthropicApiKey) {
        this.anthropicApiKey = anthropicApiKey;
    }

    public String getAnthropicModel() {
        return anthropicModel;
    }

    public void setAnthropicModel(String anthropicModel) {
        this.anthropicModel = anthropicModel;
    }

    public String getOpenaiApiKey() {
        return openaiApiKey;
    }

    public void setOpenaiApiKey(String openaiApiKey) {
        this.openaiApiKey = openaiApiKey;
    }

    public String getOpenaiModel() {
        return openaiModel;
    }

    public void setOpenaiModel(String openaiModel) {
        this.openaiModel = openaiModel;
    }

    public BigDecimal getConfidenceThreshold() {
        return confidenceThreshold;
    }

    public void setConfidenceThreshold(BigDecimal confidenceThreshold) {
        this.confidenceThreshold = confidenceThreshold;
    }

    public BigDecimal getFraudRiskThreshold() {
        return fraudRiskThreshold;
    }

    public void setFraudRiskThreshold(BigDecimal fraudRiskThreshold) {
        this.fraudRiskThreshold = fraudRiskThreshold;
    }
}
