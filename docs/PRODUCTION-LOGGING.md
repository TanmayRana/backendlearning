# Production-Ready Logging Architecture Guide

This document describes the logging architecture implemented for the **Spring Boot Backend Lab** (`backendLearning`), built for enterprise resilience, high observability, security, and cloud/VPS readiness (e.g., Docker, Linux VPS, Grafana Loki, Alloy, Promtail).

---

## 1. Architecture Overview

```
                      Client Request
                           │
                           ▼
             ┌───────────────────────────┐
             │    CorrelationIdFilter    │ (Order -101)
             │  • Extracts or creates    │
             │    X-Request-ID &         │
             │    X-Trace-ID             │
             │  • Populates MDC Context  │
             └─────────────┬─────────────┘
                           │
                           ▼
             ┌───────────────────────────┐
             │   RequestLoggingFilter    │ (Order -100)
             │  • Safe URI & Method log  │
             │  • Captures status & time │
             │  • Suppresses noisy paths │
             └─────────────┬─────────────┘
                           │
                           ▼
        ┌─────────────────────────────────────┐
        │  Controller ➔ Service ➔ Repository  │
        │  • Log via SLF4J @Slf4j            │
        │  • MDC keys bound automatically     │
        └──────────────────┬──────────────────┘
                           │
                           ▼
                  GlobalExceptionHandler
               (Captures uncaught exceptions,
                logs error with MDC context)
                           │
                           ▼
                 Logback Engine & MDC
             ┌─────────────┴─────────────┐
             ▼                           ▼
    [Console Appender]         [Rolling File Appender]
    • dev: Pretty ANSI         • prod: JSON format
    • prod: Logstash JSON        (app.log & gzip archives)
             │                           │
             ▼                           ▼
    Docker stdout / stderr       Linux VPS /var/log/
             │                           │
             └─────────────┬─────────────┘
                           ▼
             Log Aggregator (Grafana Alloy)
                           ▼
                     Grafana Loki
                           ▼
                   Grafana Dashboard
```

---

## 2. Key Components & Implementation

### 2.1 Dependencies (`pom.xml`)
- **SLF4J & Logback**: Built into `spring-boot-starter-web`.
- **Logstash Logback Encoder**: `net.logstash.logback:logstash-logback-encoder:7.4` provides high-throughput, structured JSON formatting with built-in MDC and stack trace formatting.

### 2.2 Filters & Order of Execution
1. **`CorrelationIdFilter` (`Ordered.HIGHEST_PRECEDENCE + 9` / `-101`)**:
   - Inspects headers `X-Request-ID` and `X-Trace-ID`.
   - Sanitizes values to prevent CRLF log injection (`^[a-zA-Z0-9-_]{1,64}$`).
   - If missing or invalid, generates a new UUID.
   - Sets response headers so clients can reference failures by ID.
   - Puts `requestId` and `traceId` into Logback's `MDC`.
   - Clears `MDC` inside a `finally` block to prevent thread pool leakage.

2. **`RequestLoggingFilter` (`Ordered.HIGHEST_PRECEDENCE + 10` / `-100`)**:
   - Skips noise endpoints: `/favicon.ico`, `/actuator/health`, `/swagger-ui/**`, `/v3/api-docs/**`.
   - Logs incoming request: HTTP Method, Path, Client IP.
   - Measures execution latency in milliseconds.
   - Logs outgoing response status code and execution duration.

3. **`GlobalExceptionHandler`**:
   - Catches all domain and uncaught exceptions.
   - Injects `requestId` into standardized error responses (`ApiResponse.error(...)`).
   - Emits structured error logs with full stack traces for 5xx errors and warnings for 4xx validation failures.

---

## 3. Logback Configuration (`logback-spring.xml`)

Located at `src/main/resources/logback-spring.xml`.

### Key Policies:
- **Rolling Policy**: `SizeAndTimeBasedRollingPolicy`
- **Max File Size**: `100MB`
- **Total Size Cap**: `5GB` (Configurable via `app.logging.total-size-cap`)
- **Max History**: `30 days` (Configurable via `app.logging.max-history`)
- **Compression**: Automatic `.gz` compression for all rolled archive files.
- **Archive Path**: `logs/archive/backend-learning-%d{yyyy-MM-dd}.%i.log.gz`

### Profiles:
- **`dev` / `default`**: Console outputs colorized ANSI format with PID, timestamp, thread, logger name, and MDC correlation IDs.
- **`prod`**: Console outputs structured JSON (for Docker/Kubernetes container collectors) and `ROLLING_FILE_JSON` writes JSON records into `logs/backend-learning.log`.
- **`test`**: Minimal console logging (`WARN` level) to keep unit and integration test outputs clean and fast.

---

## 4. Security & Sanitization Rules

1. **Header Masking**:
   - Never log headers containing sensitive credentials: `Authorization`, `Proxy-Authorization`, `Cookie`, `Set-Cookie`, `X-API-KEY`.
2. **Payload Sanitization**:
   - Never log raw request bodies containing fields such as `password`, `newPassword`, `token`, `secret`, `cvv`, or `creditCard`.
3. **CRLF Injection Prevention**:
   - All incoming tracking IDs from HTTP headers are checked with regex validation before placing them in the MDC.

---

## 5. Deployment & Production Operations

### 5.1 Docker Best Practice
In Docker/containerized environments, containers should log structured JSON directly to `STDOUT` / `STDERR`.
```yaml
# docker-compose.yml snippet
services:
  backend:
    image: backend-learning:latest
    environment:
      - SPRING_PROFILES_ACTIVE=prod
    logging:
      driver: "json-file"
      options:
        max-size: "100m"
        max-file: "5"
```

### 5.2 Linux VPS Operations (Commands)

#### Real-time Monitoring
```bash
# View live application log
tail -f logs/backend-learning.log

# View live container log (if using Docker)
docker logs -f --tail 200 backend-learning-app

# View systemd service log (if using systemd)
journalctl -u backend-learning.service -f -n 100
```

#### Searching & Filtering
```bash
# Search for a specific Request ID across active and gzipped archives
grep "req-12345" logs/backend-learning.log
zgrep "req-12345" logs/archive/*.log.gz

# Filter for ERROR lines only
grep '"level":"ERROR"' logs/backend-learning.log | jq .
```

---

## 6. Centralized Monitoring (Grafana Loki & Alloy)

### Low Cardinality Strategy
To avoid Loki index explosion (Out of Memory), **only low-cardinality values** should be Loki index labels:
- `application: "backend-learning"`
- `environment: "production"`
- `service: "api"`

**High-cardinality values** like `requestId`, `traceId`, `customerId`, and `userId` remain inside the **JSON log body** and are queried using LogQL:

```logql
{application="backend-learning", environment="production"} 
  | json 
  | requestId = "1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d"
```

### Grafana Alloy Configuration Snippet (`config.alloy`)
```alloy
local.file_match "app_logs" {
  path_targets = [{
    __path__ = "/var/log/backend-learning/*.log",
    app      = "backend-learning",
    env      = "production",
  }]
}

loki.source.file "app_scrape" {
  targets    = local.file_match.app_logs.targets
  forward_to = [loki.write.endpoint.receiver]
}

loki.write "endpoint" {
  endpoint {
    url = "http://loki:3100/loki/api/v1/push"
  }
}
```
