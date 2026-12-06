package com.example.backendLearning.common.logging;

import com.example.backendLearning.config.logging.LoggingProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Production-ready HTTP Request Logging Filter.
 * - Safely logs HTTP method, URI, response status, client IP, user agent, and execution latency.
 * - Never logs sensitive headers (Authorization, Cookies, API Keys).
 * - Avoids full request/response body logging to comply with privacy, PCI-DSS, and GDPR regulations.
 * - Excludes noisy health checks and static files.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private final LoggingProperties loggingProperties;

    public RequestLoggingFilter(@Autowired(required = false) LoggingProperties loggingProperties) {
        this.loggingProperties = loggingProperties != null ? loggingProperties : new LoggingProperties();
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();

        // Skip static resources and documentation paths from heavy logging
        if (isExcludedPath(path) || !loggingProperties.isHttpLoggingEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        long startTime = System.currentTimeMillis();
        String method = request.getMethod();
        String queryString = request.getQueryString() != null ? "?" + request.getQueryString() : "";
        String clientIp = resolveClientIp(request);
        String userAgent = request.getHeader("User-Agent");

        try {
            filterChain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            int status = response.getStatus();

            if (status >= 500) {
                log.error("HTTP {} {}{} - Status: {} - Duration: {}ms - ClientIP: {} - UserAgent: {}",
                        method, path, queryString, status, duration, clientIp, userAgent);
            } else if (status >= 400) {
                log.warn("HTTP {} {}{} - Status: {} - Duration: {}ms - ClientIP: {} - UserAgent: {}",
                        method, path, queryString, status, duration, clientIp, userAgent);
            } else {
                log.info("HTTP {} {}{} - Status: {} - Duration: {}ms - ClientIP: {}",
                        method, path, queryString, status, duration, clientIp);
            }
        }
    }

    private boolean isExcludedPath(String path) {
        return path.contains("favicon.ico") ||
               path.startsWith("/v3/api-docs") ||
               path.startsWith("/swagger-ui") ||
               path.startsWith("/actuator/health");
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader != null && !xfHeader.isEmpty() && !"unknown".equalsIgnoreCase(xfHeader)) {
            return xfHeader.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
