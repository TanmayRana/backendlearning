package com.example.backendLearning.config.logging;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.logging")
public class LoggingProperties {

    /**
     * HTTP Header name for client-provided or generated request correlation ID.
     */
    private String requestIdHeader = "X-Request-ID";

    /**
     * Enable or disable detailed HTTP request/response logging.
     */
    private boolean httpLoggingEnabled = true;

    /**
     * Set of sensitive header names to mask in logs.
     */
    private Set<String> maskedHeaders = Set.of(
            "authorization", "proxy-authorization", "cookie", "set-cookie", "x-api-key"
    );

    /**
     * Maximum payload length for logged request/response bodies before truncation.
     */
    private int maxPayloadLength = 1000;
}
