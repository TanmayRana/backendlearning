package com.example.backendLearning.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Filter responsible for Request ID and Trace ID correlation.
 * - Extracts or generates valid correlation IDs.
 * - Populates SLF4J MDC context so EVERY log statement during the request includes requestId and traceId.
 * - Sets correlation headers on the HTTP response.
 * - Guarantees MDC cleanup in a finally block to prevent thread pool memory leaks.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-ID";
    public static final String TRACE_ID_HEADER = "X-Trace-ID";
    public static final String MDC_REQUEST_ID_KEY = "requestId";
    public static final String MDC_TRACE_ID_KEY = "traceId";

    // Strictly validate incoming request ID: alphanumeric plus hyphens/underscores, max 64 chars
    private static final Pattern VALID_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9-_]{1,64}$");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String requestId = resolveId(request.getHeader(REQUEST_ID_HEADER), "req-");
        String traceId = resolveId(request.getHeader(TRACE_ID_HEADER), "trace-");

        try {
            MDC.put(MDC_REQUEST_ID_KEY, requestId);
            MDC.put(MDC_TRACE_ID_KEY, traceId);

            // Expose correlation IDs in the HTTP response headers
            response.setHeader(REQUEST_ID_HEADER, requestId);
            response.setHeader(TRACE_ID_HEADER, traceId);

            filterChain.doFilter(request, response);
        } finally {
            // Clean up MDC to prevent thread pollution in pooled web server threads (Tomcat worker threads)
            MDC.remove(MDC_REQUEST_ID_KEY);
            MDC.remove(MDC_TRACE_ID_KEY);
        }
    }

    private String resolveId(String candidateHeader, String prefix) {
        if (candidateHeader != null) {
            String trimmed = candidateHeader.trim();
            if (VALID_ID_PATTERN.matcher(trimmed).matches()) {
                return trimmed;
            }
        }
        return prefix + UUID.randomUUID().toString();
    }
}
