package com.scoreverse.common.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RateLimitConfig {

    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;

    public RateLimitConfig(RateLimitProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Bean
    public RateLimitingFilter rateLimitingFilter() {
        return new RateLimitingFilter(
                properties,
                buildCache(properties.getAuthCapacity()),
                buildCache(properties.getStreamCapacity()),
                buildCache(properties.getDownloadCapacity()),
                buildCache(properties.getIpnCapacity()),
                objectMapper
        );
    }

    // Prevent Spring Boot from auto-registering the filter into the servlet chain.
    // Rate limiting is applied via Spring Security's filter chain only.
    @Bean
    public FilterRegistrationBean<RateLimitingFilter> rateLimitingFilterRegistration(
            RateLimitingFilter rateLimitingFilter
    ) {
        FilterRegistrationBean<RateLimitingFilter> reg = new FilterRegistrationBean<>(rateLimitingFilter);
        reg.setEnabled(false);
        return reg;
    }

    private static LoadingCache<String, Bucket> buildCache(int capacity) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(capacity)
                .refillGreedy(capacity, Duration.ofMinutes(1))
                .build();
        return Caffeine.newBuilder()
                .expireAfterAccess(2, TimeUnit.MINUTES)
                .build(key -> Bucket.builder().addLimit(limit).build());
    }
}
