package com.example.access_control.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Set;

/**
 * Limits login and signup attempts per client IP using a fixed-window counter in Redis.
 * If Redis is unreachable the request is allowed (fail open) so an outage never locks users out.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private static final Set<String> LIMITED_PATHS = Set.of("/api/auth/login", "/api/auth/signup");
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final StringRedisTemplate redis;
    private final int maxRequestsPerWindow;

    public RateLimitFilter(StringRedisTemplate redis,
                           @Value("${app.rate-limit.auth-requests-per-minute:10}") int maxRequestsPerWindow) {
        this.redis = redis;
        this.maxRequestsPerWindow = maxRequestsPerWindow;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !LIMITED_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String key = "rate:" + request.getRequestURI() + ":" + request.getRemoteAddr();

        try {
            Long count = redis.opsForValue().increment(key);

            // Make sure the counter always expires, even if an earlier call crashed before setting it.
            Long ttl = redis.getExpire(key);
            if (ttl != null && ttl < 0) {
                redis.expire(key, WINDOW);
            }

            if (count != null && count > maxRequestsPerWindow) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setHeader("Retry-After", String.valueOf(WINDOW.toSeconds()));
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write(
                        "{\"status\":429,\"error\":\"Too Many Requests\","
                                + "\"message\":\"Too many attempts. Try again in a minute.\"}");
                return;
            }
        } catch (Exception e) {
            log.warn("Rate limiter unavailable, allowing request: {}", e.getMessage());
        }

        chain.doFilter(request, response);
    }
}
