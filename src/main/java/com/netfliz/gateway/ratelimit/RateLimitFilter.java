package com.netfliz.gateway.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiterService rateLimiterService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String rateLimitKey = resolveRateLimitKey(request);

        if (!rateLimiterService.tryAcquire(rateLimitKey)) {
            log.warn("Rate limit exceeded for key: {}", rateLimitKey);

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);

            // Write JSON response manually to avoid ObjectMapper dependency issues
            String jsonResponse = String.format(
                    "{\"success\":false,\"message\":\"Rate limit exceeded. Please try again later.\",\"error\":\"RATE_LIMIT_EXCEEDED\",\"timestamp\":%d}",
                    Instant.now().toEpochMilli());

            response.getWriter().write(jsonResponse);
            return;
        }

        // Add rate limit headers
        long remainingTokens = rateLimiterService.getAvailableTokens(rateLimitKey);
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remainingTokens));

        filterChain.doFilter(request, response);
    }

    private String resolveRateLimitKey(HttpServletRequest request) {
        // Try to get authenticated user ID first
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return "user:" + authentication.getPrincipal().toString();
        }

        // Fallback to IP address
        String clientIp = getClientIpAddress(request);
        return "ip:" + clientIp;
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Skip rate limiting for health check endpoints
        String path = request.getRequestURI();
        return path.startsWith("/health") || path.startsWith("/actuator");
    }
}
