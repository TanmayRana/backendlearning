# Production-Ready Redis Caching Architecture

For the current PostgreSQL and Redis services and their network settings, use the [Compose deployment guide](COMPOSE-DEPLOYMENT.md). The older local infrastructure example below describes a previous setup.

This document describes the production Redis caching architecture configured for the **Spring Boot Backend Lab** (`backendLearning`).

---

## 1. Local & Production Infrastructure

### 1.1 Local Docker Environment
Your local machine has Docker running with the `redis-stack` container exposing:
- **Redis port**: `localhost:6379`
- **RedisInsight UI**: `http://localhost:8001` (Inspect keys, TTLs, and memory usage visually)

The [docker-compose.yml](file:///d:/Sprint%20Boot/backendLearning/backendLearning/docker-compose.yml) now includes the production Redis service:
```yaml
services:
  mysql:
    image: mysql:8.0
    container_name: backend_learning_mysql
    ...
  redis:
    image: redis:7.2-alpine
    container_name: backend_learning_redis
    command: redis-server --appendonly yes --maxmemory 256mb --maxmemory-policy allkeys-lru
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
```

---

## 2. Configuration & Serialization (`RedisConfig.java`)

Located at [RedisConfig.java](file:///d:/Sprint%20Boot/backendLearning/backendLearning/src/main/java/com/example/backendLearning/config/redis/RedisConfig.java).

- **Connection Pool**: Lettuce connection pooling configured in [application.yaml](file:///d:/Sprint%20Boot/backendLearning/backendLearning/src/main/resources/application.yaml):
  - `max-active: 16`
  - `max-idle: 8`
  - `min-idle: 2`
  - `timeout: 2000ms`
- **Key Prefix**: `backend_learning:`
- **Null Value Caching**: Disabled to prevent caching empty/failed queries.
- **Serialization**: `GenericJackson2JsonRedisSerializer` with `JavaTimeModule` for `Instant` and `LocalDate` fields. Data stored in Redis is human-readable JSON.

### Cache Names & TTL (Time-To-Live) Strategy

| Cache Name | TTL | Cache Invalidation Trigger |
|---|---|---|
| `customers` | 15 minutes | `@CachePut` on Update/Patch, `@CacheEvict` on Delete |
| `products` | 30 minutes | `@CachePut` on Update/Patch, `@CacheEvict` on Delete |
| `appointments` | 10 minutes | `@CachePut` on Update/Patch, `@CacheEvict` on Delete |
| `invoices` | 15 minutes | `@CachePut` on Status Update, `@CacheEvict` on Delete |
| `payments` | 15 minutes | Read-through on `getPaymentById` |
| `notifications` | 5 minutes | `@CachePut` on `markAsRead`, `@CacheEvict` on Delete |

---

## 3. Implemented Modules & Caching Behavior

All controllers and service implementations are wired for high performance:

1. **Customers**:
   - `GET /api/v1/customers/{id}`: Cached with key `#id`.
   - `PUT /api/v1/customers/{id}` & `PATCH`: Refreshes cache entry via `@CachePut(key = "#id")`.
   - `DELETE /api/v1/customers/{id}`: Purges key via `@CacheEvict(key = "#id")`.

2. **Products**:
   - `GET /api/v1/products/{id}`: Cached with key `#id`.
   - `PUT` & `PATCH`: Refreshes cache entry.
   - `DELETE`: Evicts key.

3. **Appointments**:
   - `GET /api/v1/appointments/{id}`: Cached with key `#id`.
   - `PUT` & `PATCH`: Refreshes cache entry.
   - `DELETE`: Evicts key.

4. **Invoices**:
   - `GET /api/v1/invoices/{id}`: Cached with key `#id`.
   - `PATCH /api/v1/invoices/{id}/status`: Refreshes cache entry.
   - `DELETE`: Evicts key.

5. **Payments**:
   - `GET /api/v1/payments/{id}`: Cached with key `#id`.

6. **Notifications**:
   - `GET /api/v1/notifications/{id}`: Cached with key `#id`.
   - `PATCH /api/v1/notifications/{id}/read`: Refreshes cache entry.
   - `DELETE`: Evicts key.

---

## 4. How to Verify Locally

1. Start your Spring Boot application:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
2. Call any entity endpoint (e.g. `GET http://localhost:8080/api/v1/customers/1`):
   - First call queries MySQL and caches the JSON response in Redis.
   - Second call returns instantly from Redis with 0 database queries.
3. Open RedisInsight in your browser:
   - Navigate to `http://localhost:8001`
   - You will see keys such as `backend_learning:customers::1` formatted cleanly as JSON.
