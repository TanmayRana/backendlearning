package com.example.backendLearning.common.logging;

import com.example.backendLearning.config.logging.LoggingProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.ServletException;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class LoggingFilterTest {

    private CorrelationIdFilter correlationIdFilter;
    private RequestLoggingFilter requestLoggingFilter;
    private LoggingProperties loggingProperties;

    @BeforeEach
    void setUp() {
        correlationIdFilter = new CorrelationIdFilter();
        loggingProperties = new LoggingProperties();
        requestLoggingFilter = new RequestLoggingFilter(loggingProperties);
        MDC.clear();
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    @DisplayName("Should generate new X-Request-ID and X-Trace-ID when incoming request has none")
    void shouldGenerateCorrelationIdsWhenMissing() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/customers");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        correlationIdFilter.doFilter(request, response, filterChain);

        String requestId = response.getHeader(CorrelationIdFilter.REQUEST_ID_HEADER);
        String traceId = response.getHeader(CorrelationIdFilter.TRACE_ID_HEADER);

        assertThat(requestId).isNotBlank();
        assertThat(traceId).isNotBlank();
        // After filter chain finishes, MDC should be thoroughly cleared
        assertThat(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY)).isNull();
        assertThat(MDC.get(CorrelationIdFilter.MDC_TRACE_ID_KEY)).isNull();
    }

    @Test
    @DisplayName("Should propagate valid incoming X-Request-ID and X-Trace-ID")
    void shouldPropagateValidCorrelationIds() throws ServletException, IOException {
        String existingRequestId = "req-12345-abcde";
        String existingTraceId = "trace-67890-xyz";

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/customers");
        request.addHeader(CorrelationIdFilter.REQUEST_ID_HEADER, existingRequestId);
        request.addHeader(CorrelationIdFilter.TRACE_ID_HEADER, existingTraceId);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        correlationIdFilter.doFilter(request, response, filterChain);

        assertThat(response.getHeader(CorrelationIdFilter.REQUEST_ID_HEADER)).isEqualTo(existingRequestId);
        assertThat(response.getHeader(CorrelationIdFilter.TRACE_ID_HEADER)).isEqualTo(existingTraceId);
    }

    @Test
    @DisplayName("Should sanitize and regenerate invalid or malicious X-Request-ID")
    void shouldRegenerateOnInvalidCorrelationId() throws ServletException, IOException {
        String maliciousRequestId = "malicious<script>alert(1)</script>\nCRLF-Injection";

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/customers");
        request.addHeader(CorrelationIdFilter.REQUEST_ID_HEADER, maliciousRequestId);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        correlationIdFilter.doFilter(request, response, filterChain);

        String sanitizedRequestId = response.getHeader(CorrelationIdFilter.REQUEST_ID_HEADER);
        assertThat(sanitizedRequestId).isNotNull();
        assertThat(sanitizedRequestId).isNotEqualTo(maliciousRequestId);
        assertThat(sanitizedRequestId).matches("^[a-zA-Z0-9-_]{1,64}$");
    }

    @Test
    @DisplayName("Should ensure MDC context is available inside the filter chain and purged afterwards")
    void shouldMaintainMdcDuringChainAndCleanUpAfterward() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/products");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean[] mdcVerifiedInsideChain = new boolean[]{false};

        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                String reqId = MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY);
                String traceId = MDC.get(CorrelationIdFilter.MDC_TRACE_ID_KEY);
                if (reqId != null && !reqId.isBlank() && traceId != null && !traceId.isBlank()) {
                    mdcVerifiedInsideChain[0] = true;
                }
            }
        };

        correlationIdFilter.doFilter(request, response, chain);

        assertThat(mdcVerifiedInsideChain[0]).isTrue();
        assertThat(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY)).isNull();
        assertThat(MDC.get(CorrelationIdFilter.MDC_TRACE_ID_KEY)).isNull();
    }

    @Test
    @DisplayName("RequestLoggingFilter should safely process excluded paths without errors")
    void shouldHandleNoiseExcludedPathsGracefully() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        requestLoggingFilter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(200);
    }
}
