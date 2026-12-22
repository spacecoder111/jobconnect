package com.jobconnect.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int AUTH_LIMIT = 25;
    private static final int PAYMENT_LIMIT = 30;
    private static final int GENERAL_LIMIT = 150;

    private final Map<String, WindowBucket> buckets = new ConcurrentHashMap<>();
    private volatile long lastCleanup = System.currentTimeMillis();

    private static final class WindowBucket {
        final long windowStart;
        final AtomicInteger count;

        WindowBucket(long windowStart) {
            this.windowStart = windowStart;
            this.count = new AtomicInteger(1);
        }
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/actuator") || path.startsWith("/api/webhooks/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String group;
        int limit;
        if (path.startsWith("/api/auth/")) {
            group = "auth";
            limit = AUTH_LIMIT;
        } else if (path.startsWith("/api/payments/")) {
            group = "pay";
            limit = PAYMENT_LIMIT;
        } else {
            group = "gen";
            limit = GENERAL_LIMIT;
        }

        String ip = extractClientIp(request);
        String key = group + ":" + ip;
        long now = System.currentTimeMillis();

        cleanupIfNeeded(now);

        WindowBucket bucket = buckets.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStart >= WINDOW_MS) {
                return new WindowBucket(now);
            }
            existing.count.incrementAndGet();
            return existing;
        });

        int remaining = Math.max(0, limit - bucket.count.get());
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

        if (bucket.count.get() > limit) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", "60");
            response.getWriter().write("""
                    {"success":false,"code":"RATE_LIMITED","message":"Too many requests. Please wait a minute and try again.","timestamp":"%s"}
                    """.formatted(Instant.now()));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void cleanupIfNeeded(long now) {
        if (now - lastCleanup > WINDOW_MS * 2) {
            lastCleanup = now;
            buckets.entrySet().removeIf(entry -> now - entry.getValue().windowStart > WINDOW_MS * 2);
        }
    }

    public static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
