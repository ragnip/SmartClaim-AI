package com.smartclaim.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Bound from smartclaim.jwt.* (see config-repo/application.yml) - must match the secret user-service signs with. */
@Configuration
@ConfigurationProperties(prefix = "smartclaim.jwt")
public class GatewayJwtProperties {

    private String secret;
    private long expirationMs = 3_600_000L;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    public void setExpirationMs(long expirationMs) {
        this.expirationMs = expirationMs;
    }
}
