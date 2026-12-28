package com.devsync.filter;

import com.devsync.dto.response.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IP-based API rate limiting using Bucket4j token bucket algorithm.
 * Each unique IP address gets its own bucket.
 *
 * Defaults: 100 requests per minute (configurable via application.yml).
 * Exceeding the limit returns 429 Too Many Requests.
 *
 * Limitation: IP-based buckets are in-memory and are not shared across
 * multiple instances. For multi-node deployments, use Bucket4j with Redis
 * backend.
 */
@Component
@Order(1) // Run before JWT filter
@Slf4j
public class RateLimitingFilter implements Filter {

    @Value("${devsync.rate-limit.capacity:100}")
    private long capacity;

    @Value("${devsync.rate-limit.refill-per-minute:100}")
    private long refillPerMinute;

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String ip = getClientIp(httpRequest);

        Bucket bucket = buckets.computeIfAbsent(ip, this::newBucket);

        if (bucket.tryConsume(1)) {
            chain.doFilter(request, response);
        } else {
            log.warn("Rate limit exceeded for IP: {}", ip);
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            httpResponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
            httpResponse.setHeader("Retry-After", "60");
            objectMapper.writeValue(httpResponse.getWriter(),
                    new ErrorResponse("RATE_LIMIT_EXCEEDED", "Too many requests. Please try again in a minute."));
        }
    }

    private Bucket newBucket(String ip) {
        Bandwidth limit = Bandwidth.classic(capacity,
                Refill.greedy(refillPerMinute, Duration.ofMinutes(1)));
        return Bucket.builder().addLimit(limit).build();
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isEmpty()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
