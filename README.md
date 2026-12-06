# Spring Boot Backend Lab — Enterprise REST API Reference

A Spring Boot REST API practice application with feature-based modules, database migrations, pagination, filtering, caching, and a single-host deployment configuration.

---

## 1. Technology Stack

- **Language**: Java 17 LTS
- **Framework**: Spring Boot 4.2
- **Persistence**: Spring Data JPA, Hibernate ORM
- **Database**: PostgreSQL / H2 (testing)
- **Database Migrations**: Flyway
- **Validation**: Jakarta Bean Validation (`@Valid`, `@NotNull`, `@NotBlank`, `@DecimalMin`, `@Future`, etc.)
- **Documentation**: Springdoc OpenAPI 3 / Swagger UI
- **Code Boilerplate**: Project Lombok
- **Testing**: JUnit 5, Mockito, MockMvc

---

## 2. Architecture Overview

Follows a strict **Feature-Based Layered Architecture**:

```
src/main/java/com/example/backendLearning/
│
├── common/                               # Cross-cutting reusable infrastructure
│   ├── api/
│   │   ├── ApiResponse.java              # Generic response envelope
│   │   ├── PageResponse.java             # Offset pagination envelope
│   │   ├── SliceResponse.java            # Slice pagination envelope
│   │   └── CursorResponse.java           # Keyset / Cursor pagination envelope
│   ├── entity/
│   │   └── BaseAuditableEntity.java      # JPA Auditing (createdAt, updatedAt)
│   └── exception/
│       ├── ErrorResponse.java            # Standard error envelope
│       ├── GlobalExceptionHandler.java   # Centralized @RestControllerAdvice
│       ├── ResourceNotFoundException.java
│       ├── DuplicateResourceException.java
│       └── InvalidPaginationException.java
│
├── config/
│   └── OpenApiConfig.java                # Swagger UI OpenAPI configuration
│
└── modules/
    ├── customer/                         # Module 1: Customer Management
    ├── product/                          # Module 2: Product Catalog & Inventory
    ├── appointment/                      # Module 3: Scheduling & Calendar
    ├── invoice/                          # Module 4: Invoicing & Aggregated Line Items
    ├── payment/                          # Module 5: Payments, Ledger & Refunds
    └── notification/                     # Module 6: Multi-channel Notifications
```

Each module follows:
`Controller → Service Interface → Service Implementation → Repository (Spring Data JPA) → Database`
and utilizes DTOs (`*Request`, `*PatchRequest`, `*Response`) and dedicated Mappers. Entities are **never** exposed directly to API clients.

---

## 3. Database Schema & Flyway Migrations

Migrations are managed via Flyway under `src/main/resources/db/migration/`:
- `V1__create_customers_table.sql`: Customer table with indexed email and status.
- `V2__create_products_table.sql`: Product catalog with SKU uniqueness, categories, and price indexing.
- `V3__create_appointments_table.sql`: Appointments with FK to customer (`ON DELETE RESTRICT`).
- `V4__create_invoices_tables.sql`: Invoices and invoice line items (`ON DELETE CASCADE` on items).
- `V5__create_payments_table.sql`: Payment transactions with unique transaction references.
- `V6__create_notifications_table.sql`: Notification audit log across channels (Email, SMS, Push, In-App).

---

## 4. Pagination Strategies Explained

This application demonstrates three distinct pagination strategies across every module:

### Strategy A: Offset Pagination (`Page<T>`)
- **How it works**: Uses `page` and `size` parameters (`LIMIT size OFFSET page * size`) and executes a companion `SELECT COUNT(*)` query to calculate total elements and total pages.
- **Endpoint Example**: `GET /api/v1/customers?page=0&size=10&sort=createdAt,desc`
- **When to use**: Desktop data tables, administrative dashboards where users need to jump to specific page numbers (e.g., page 5 of 12).
- **Trade-off**: At a large offset, PostgreSQL still has to compute and skip the preceding rows before returning the requested page.

### Strategy B: Slice Pagination (`Slice<T>`)
- **How it works**: Executes `LIMIT size + 1` behind the scenes to determine if another page exists (`hasNext()`), completely eliminating the expensive `COUNT(*)` query.
- **Endpoint Example**: `GET /api/v1/customers/sliced?page=0&size=10`
- **When to use**: Infinite scroll mobile feeds or "Load More" buttons where displaying total page count is not necessary.

### Strategy C: Keyset / Cursor Pagination (`CursorResponse<T>`)
- **How it works**: Uses an indexed column (e.g., `id`) to fetch records strictly greater than the given cursor (`WHERE id > :cursorId ORDER BY id ASC LIMIT :limit + 1`).
- **Endpoint Example**: `GET /api/v1/customers/cursor?cursorId=15&limit=10`
- **When to use**: Real-time high-throughput feeds, event logs, and massive datasets. Prevents OFFSET degradation and avoids skipping or duplicating records if data is inserted while paging.

### Strategy D: Infinite Scroll Pagination (`ScrollResponse<T>`)
- **How it works**: Industry-standard infinite scroll protocol (used by Instagram, Twitter, Slack). Converts the internal boundary record ID into an opaque URL-safe Base64 cursor token. Returns `hasMore`, `nextCursor`, and `prevCursor` for seamless forward and backward feed scrolling.
- **Endpoint Example**: `GET /api/v1/customers/scroll?cursor=Mw&limit=10`
- **When to use**: Modern web and mobile frontends (React Virtualized, Flutter, iOS/Android UI Collection Views) implementing dynamic endless scrolling feeds.

---

## 5. Standardized Response Format

### Successful Response:
```json
{
  "success": true,
  "message": "Operation successful",
  "data": {},
  "timestamp": "2026-11-21T01:42:00Z"
}
```

### Error Response:
```json
{
  "success": false,
  "status": 400,
  "error": "Validation Failed",
  "message": "Input validation failed for one or more fields",
  "path": "/api/v1/products",
  "validationErrors": {
    "price": "Price must be strictly positive"
  },
  "timestamp": "2026-11-21T01:42:00Z"
}
```

---

## 6. API Reference (All Modules)

### Customers (`/api/v1/customers`)
- `POST /api/v1/customers`: Create customer
- `GET /api/v1/customers`: Offset paged search (name, email, status, date filters)
- `GET /api/v1/customers/sliced`: Slice pagination
- `GET /api/v1/customers/cursor`: Cursor pagination
- `GET /api/v1/customers/{id}`: Get customer by ID
- `PUT /api/v1/customers/{id}`: Full update
- `PATCH /api/v1/customers/{id}`: Partial update
- `DELETE /api/v1/customers/{id}`: Delete customer

### Products (`/api/v1/products`)
- `POST /api/v1/products`: Create product
- `GET /api/v1/products`: Filter by name, category, status, minPrice, maxPrice
- `GET /api/v1/products/sliced`: Slice pagination
- `GET /api/v1/products/cursor`: Cursor pagination
- `GET /api/v1/products/{id}`: Get product by ID
- `PUT /api/v1/products/{id}`: Full update
- `PATCH /api/v1/products/{id}`: Partial update
- `DELETE /api/v1/products/{id}`: Delete product

### Appointments (`/api/v1/appointments`)
- `POST /api/v1/appointments`: Schedule appointment (validates customer and future date)
- `GET /api/v1/appointments`: Filter by customerId, email, status, date range
- `GET /api/v1/appointments/sliced`: Slice pagination
- `GET /api/v1/appointments/cursor`: Cursor pagination
- `GET /api/v1/appointments/{id}`: Get appointment by ID
- `PUT /api/v1/appointments/{id}`: Full update
- `PATCH /api/v1/appointments/{id}`: Partial update
- `DELETE /api/v1/appointments/{id}`: Delete appointment

### Invoices (`/api/v1/invoices`)
- `POST /api/v1/invoices`: Create invoice with line items (calculates tax, subtotal, total)
- `GET /api/v1/invoices`: Filter by invoiceNumber, customerId, status, dueDate
- `GET /api/v1/invoices/sliced`: Slice pagination
- `GET /api/v1/invoices/cursor`: Cursor pagination
- `GET /api/v1/invoices/{id}`: Get invoice by ID (includes line items)
- `PATCH /api/v1/invoices/{id}/status`: Update invoice status (DRAFT, ISSUED, PAID, CANCELLED)
- `DELETE /api/v1/invoices/{id}`: Delete invoice (cascades to line items)

### Payments (`/api/v1/payments`)
- `POST /api/v1/payments`: Process payment against invoice (auto-marks invoice PAID on balance completion)
- `GET /api/v1/payments`: Filter by invoiceId, transactionRef, method, status, date range
- `GET /api/v1/payments/sliced`: Slice pagination
- `GET /api/v1/payments/cursor`: Cursor pagination
- `GET /api/v1/payments/{id}`: Get payment by ID
- `GET /api/v1/payments/txn/{transactionRef}`: Get payment by transaction reference
- `POST /api/v1/payments/{id}/refund`: Refund payment (reverts invoice to ISSUED)

### Notifications (`/api/v1/notifications`)
- `POST /api/v1/notifications`: Dispatch notification (EMAIL, SMS, IN_APP, PUSH)
- `GET /api/v1/notifications`: Filter by customerId, recipient, channel, status, date range
- `GET /api/v1/notifications/sliced`: Slice pagination
- `GET /api/v1/notifications/cursor`: Cursor pagination
- `GET /api/v1/notifications/{id}`: Get notification by ID
- `PATCH /api/v1/notifications/{id}/read`: Mark notification as READ
- `DELETE /api/v1/notifications/{id}`: Delete notification

---

## 7. How to Run Locally

Start Docker Desktop and run the following from the project root in PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\start-local.ps1
```

Open `http://localhost:8080/swagger-ui.html` or request `http://localhost:8080/api/v1/products`. Local mode binds only to localhost and allows API requests without login. To stop it and keep local data, run `docker compose --env-file deploy/local.env -f compose.yaml -f compose.local.yaml down`.

### Run Spring Boot directly

Use Java 17, a local PostgreSQL database named `backend_learning`, and a local Redis instance. Set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` to your local credentials.

```bash
./mvnw spring-boot:run
./mvnw test
```

Use `mvnw.cmd` on Windows. Swagger UI is available at `http://localhost:8080/swagger-ui.html` during development. Set `SPRING_PROFILES_ACTIVE=demo` to opt into the sample records in a development database.

For the HTTPS deployment with two Spring Boot replicas, see [Single-host production deployment](docs/COMPOSE-DEPLOYMENT.md).
