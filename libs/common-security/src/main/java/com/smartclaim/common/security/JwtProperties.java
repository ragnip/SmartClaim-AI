package com.smartclaim.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from smartclaim.jwt.* — see config-server/src/main/resources/config-repo/application.yml */
@ConfigurationProperties(prefix = "smartclaim.jwt")
public class JwtProperties {

    /** HMAC-SHA256 signing secret. Must be identical across every service that verifies tokens. */
    private String secret;

    /** Access token lifetime in milliseconds. */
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
