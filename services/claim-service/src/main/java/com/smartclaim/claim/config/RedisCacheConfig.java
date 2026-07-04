package com.smartclaim.claim.config;

import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;

/**
 * Spring Boot auto-configures a RedisCacheManager once spring-boot-starter-data-redis is on the
 * classpath and @EnableCaching is present; this customizer only tweaks per-cache TTLs and switches
 * value serialization to JSON (default is JDK serialization, which is fragile and unreadable in redis-cli).
 */
@Configuration
@EnableCaching
@EnableConfigurationProperties(CacheProperties.class)
public class RedisCacheConfig {

    public static final String CLAIM_STATUS_CACHE = "claim-status";
    public static final String DASHBOARD_SUMMARY_CACHE = "dashboard-summary";

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer(CacheProperties cacheProperties) {
        return builder -> builder
                .cacheDefaults(defaultConfig())
                .withCacheConfiguration(CLAIM_STATUS_CACHE,
                        defaultConfig().entryTtl(Duration.ofSeconds(cacheProperties.getClaimStatusTtlSeconds())))
                .withCacheConfiguration(DASHBOARD_SUMMARY_CACHE,
                        defaultConfig().entryTtl(Duration.ofSeconds(cacheProperties.getDashboardSummaryTtlSeconds())));
    }

    private RedisCacheConfiguration defaultConfig() {
        return RedisCacheConfiguration.defaultCacheConfig()
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(new GenericJackson2JsonRedisSerializer()))
                .disableCachingNullValues();
    }
}
