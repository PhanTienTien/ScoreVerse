package com.scoreverse.common.config;

import com.scoreverse.common.ratelimit.RateLimitProperties;
import com.scoreverse.identity.security.JwtProperties;
import com.scoreverse.commerce.infrastructure.vnpay.VnPayProperties;
import com.scoreverse.media.storage.MediaStorageProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
        JwtProperties.class,
        CorsProperties.class,
        MediaStorageProperties.class,
        VnPayProperties.class,
        RateLimitProperties.class
})
public class AppConfig {
}
