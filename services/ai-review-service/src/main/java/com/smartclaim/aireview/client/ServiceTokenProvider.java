package com.smartclaim.aireview.client;

import com.smartclaim.common.security.JwtTokenProvider;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mints a short-lived internal JWT so ai-review-service can call claim-service/document-service
 * REST APIs the same way any other authenticated client would - no separate service-to-service
 * auth mechanism needed since every service already trusts tokens signed with the shared
 * smartclaim.jwt.secret. ADMIN is used because it satisfies every "owner or privileged role"
 * check downstream.
 */
@Component
public class ServiceTokenProvider {

    /** Matches the SYSTEM_ACTOR_ID convention used for Kafka-driven transitions in claim-service. */
    public static final String SERVICE_ACTOR_ID = "00000000-0000-0000-0000-000000000000";

    private final JwtTokenProvider jwtTokenProvider;

    public ServiceTokenProvider(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public String mintServiceToken() {
        return jwtTokenProvider.generateToken(SERVICE_ACTOR_ID, "ai-review-service@internal", List.of("ADMIN"));
    }
}
