package com.scoreverse.common.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.common.web.ApiErrorResponse;
import com.scoreverse.identity.security.AuthenticatedUser;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

public class RateLimitingFilter extends OncePerRequestFilter {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private final RateLimitProperties properties;
    private final LoadingCache<String, Bucket> authBuckets;
    private final LoadingCache<String, Bucket> streamBuckets;
    private final LoadingCache<String, Bucket> downloadBuckets;
    private final LoadingCache<String, Bucket> ipnBuckets;
    private final ObjectMapper objectMapper;

    public RateLimitingFilter(
            RateLimitProperties properties,
            LoadingCache<String, Bucket> authBuckets,
            LoadingCache<String, Bucket> streamBuckets,
            LoadingCache<String, Bucket> downloadBuckets,
            LoadingCache<String, Bucket> ipnBuckets,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.authBuckets = authBuckets;
        this.streamBuckets = streamBuckets;
        this.downloadBuckets = downloadBuckets;
        this.ipnBuckets = ipnBuckets;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        if (!properties.isEnabled()) {
            chain.doFilter(request, response);
            return;
        }

        String uri = request.getRequestURI();
        String method = request.getMethod();
        BucketEntry entry = resolveBucketEntry(uri, method);

        if (entry != null) {
            String key = resolveKey(request, entry.useUserId());
            Bucket bucket = entry.cache().get(key);
            if (bucket != null && !bucket.tryConsume(1)) {
                rejectTooManyRequests(response);
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private BucketEntry resolveBucketEntry(String uri, String method) {
        if ("POST".equals(method) && (
                PATH_MATCHER.match("/api/v1/auth/login", uri) ||
                PATH_MATCHER.match("/api/v1/auth/register", uri) ||
                PATH_MATCHER.match("/api/v1/auth/refresh", uri)
        )) {
            return new BucketEntry(authBuckets, false);
        }
        if ("GET".equals(method) && PATH_MATCHER.match("/api/v1/media/*/stream", uri)) {
            return new BucketEntry(streamBuckets, true);
        }
        if ("GET".equals(method) && PATH_MATCHER.match("/api/v1/media/*/download", uri)) {
            return new BucketEntry(downloadBuckets, true);
        }
        if (PATH_MATCHER.match("/api/v1/payments/vnpay/ipn", uri)) {
            return new BucketEntry(ipnBuckets, false);
        }
        if ("POST".equals(method) && PATH_MATCHER.match("/api/v1/payments/bank-transfer/webhook", uri)) {
            return new BucketEntry(ipnBuckets, false);
        }
        return null;
    }

    private String resolveKey(HttpServletRequest request, boolean useUserId) {
        if (useUserId) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
                return "user:" + user.getId();
            }
        }
        return "ip:" + resolveClientIp(request);
    }

    private static String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void rejectTooManyRequests(HttpServletResponse response) throws IOException {
        response.setStatus(429);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(HttpHeaders.RETRY_AFTER, "60");
        objectMapper.writeValue(
                response.getOutputStream(),
                new ApiErrorResponse(ErrorCode.RATE_LIMITED, "Too many requests, please try again later")
        );
    }

    private record BucketEntry(LoadingCache<String, Bucket> cache, boolean useUserId) {
    }
}
