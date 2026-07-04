package com.smartclaim.aireview.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Two separate builders because they serve fundamentally different targets:
 * - loadBalancedWebClientBuilder resolves URIs like http://claim-service/... via Eureka.
 * - plainWebClientBuilder calls real external hosts (api.anthropic.com, api.openai.com) and
 *   must NOT go through the load-balancer filter, which would try (and fail) to resolve those
 *   hostnames as Eureka service IDs.
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class WebClientConfig {

    @Bean
    @LoadBalanced
    public WebClient.Builder loadBalancedWebClientBuilder() {
        return WebClient.builder();
    }

    @Bean
    public WebClient.Builder plainWebClientBuilder() {
        return WebClient.builder();
    }
}
