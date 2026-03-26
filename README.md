# Spring Boot Pagination & Sorting — Industry Best Practices

A fully working reference implementation of **REST API pagination and sorting** using **Spring Boot 3.4**, built to the same standards used in production APIs at companies like GitHub, Stripe, and Google.

---

## Table of Contents

1. [Technology Stack](#technology-stack)
2. [Project Structure](#project-structure)
3. [How to Run](#how-to-run)
4. [API Workflow](#api-workflow)
   - [Pagination Concepts](#pagination-concepts)
   - [Sorting Concepts](#sorting-concepts)
   - [PagedResponse Envelope](#pagedresponse-envelope)
5. [API Reference](#api-reference)
6. [Example Requests & Responses](#example-requests--responses)
7. [Swagger UI](#swagger-ui)
8. [H2 Console](#h2-console)
9. [Running Tests](#running-tests)
10. [Advantages & Industry Best Practices Applied](#advantages--industry-best-practices-applied)
11. [Scaling to Production](#scaling-to-production)

---

## Technology Stack

| Technology | Version | Purpose |
|---|---|---|
| Spring Boot | 3.4.0 | Application framework |
| Java | 17 | Language runtime |
| Maven | 3.x | Build tool |
| Spring Data JPA | (via Boot) | Data access layer, Pageable support |
| Hibernate | (via Boot) | ORM / SQL generation |
| H2 | (via Boot) | In-memory database (dev/test) |
| Lombok | (via Boot) | Boilerplate reduction |
| SpringDoc OpenAPI | 2.7.0 | Swagger UI / API documentation |
| JUnit 5 | (via Boot) | Test framework |
| Mockito | (via Boot) | Mocking framework |

---

## Project Structure

```
src/
├── main/
│   ├── java/com/example/pagination/
│   │   ├── PaginationApplication.java       # Entry point
│   │   ├── config/
│   │   │   ├── DataSeeder.java              # Seeds 35 sample products on startup
│   │   │   └── OpenApiConfig.java           # Swagger/OpenAPI metadata
│   │   ├── controller/
│   │   │   └── ProductController.java       # REST endpoints
│   │   ├── dto/
│   │   │   ├── PagedResponse.java           # Generic paginated response envelope
│   │   │   ├── ProductRequest.java          # Input DTO (validated)
│   │   │   └── ProductResponse.java         # Output DTO
│   │   ├── entity/
│   │   │   └── Product.java                 # JPA entity
│   │   ├── exception/
│   │   │   ├── GlobalExceptionHandler.java  # Centralised error handling
│   │   │   └── ResourceNotFoundException.java
│   │   ├── repository/
│   │   │   └── ProductRepository.java       # JPA repository + custom JPQL
│   │   └── service/
│   │       └── ProductService.java          # Business logic + sort validation
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/example/pagination/
        ├── controller/
        │   └── ProductControllerTest.java   # MockMvc slice tests (17 tests)
        └── service/
            └── ProductServiceTest.java      # Pure Mockito unit tests (18 tests)
```

---

## How to Run

### Prerequisites

- **Java 17+** installed (`java -version`)
- **Maven 3.6+** installed (`mvn -version`)

### Start the application

```bash
mvn spring-boot:run
```

The server starts on **http://localhost:8080**.  
On startup, **35 sample products** are automatically seeded across 5 categories.

### Build a runnable JAR

```bash
mvn clean package -DskipTests
java -jar target/springboot-pagination-sorting-1.0.0.jar
```

---

## API Workflow

### Pagination Concepts

Pagination splits a potentially large result set into smaller **pages**. Spring Data exposes pagination through the `Pageable` interface, which carries three pieces of information:

| Parameter | Description | Default |
|---|---|---|
| `page` | Zero-based page number | `0` |
| `size` | Number of items per page | `10` |
| `sort` | Sort expression(s) | `id,asc` |

**Zero-based indexing** is the industry standard (GitHub, Google APIs). Page `0` is the first page.

How it flows through the layers:

```
HTTP Request ──► Controller (@PageableDefault + @ParameterObject)
                    │
                    ▼
              Spring MVC resolves Pageable from query params
                    │
                    ▼
              Service (validates sort fields against whitelist)
                    │
                    ▼
              Repository (passes Pageable to JPA → SQL LIMIT/OFFSET)
                    │
                    ▼
              Spring Data returns Page<Entity>
                    │
                    ▼
              Service maps to Page<DTO>
                    │
                    ▼
              PagedResponse.of(page) wraps content + metadata
                    │
                    ▼
HTTP Response ◄── Controller returns ResponseEntity<PagedResponse<ProductResponse>>
```

### Sorting Concepts

Sorting is embedded in the `Pageable` object via the `sort` query parameter.

**Single field sort:**
```
GET /api/v1/products?sort=price,asc
GET /api/v1/products?sort=name,desc
```

**Multi-field sort** (repeat the `sort` parameter):
```
GET /api/v1/products?sort=category,asc&sort=price,desc
```
This sorts by `category` ascending first, then by `price` descending within the same category — exactly how `ORDER BY category ASC, price DESC` works in SQL.

**Sort Field Whitelist (Security):** The service validates all requested sort fields against a hardcoded allowed set:
```java
Set.of("id", "name", "price", "category", "stock", "createdAt", "updatedAt")
```
Any field not in this set results in a `400 Bad Request`. This prevents:
- Sorting on non-indexed or sensitive columns
- Potential SQL/JPQL injection through crafted field names

### PagedResponse Envelope

Every paginated endpoint returns a `PagedResponse<T>` — a consistent JSON envelope that gives the client **everything it needs to navigate pages** without additional requests:

```json
{
  "content": [ ...items... ],
  "page": {
    "number": 0,
    "size": 10,
    "totalElements": 35,
    "totalPages": 4,
    "first": true,
    "last": false,
    "hasNext": true,
    "hasPrevious": false,
    "empty": false
  }
}
```

| Field | Type | Description |
|---|---|---|
| `content` | Array | Items in the current page |
| `page.number` | int | Current page (0-based) |
| `page.size` | int | Items per page |
| `page.totalElements` | long | Total items across all pages |
| `page.totalPages` | int | Total number of pages |
| `page.first` | bool | Is this the first page? |
| `page.last` | bool | Is this the last page? |
| `page.hasNext` | bool | Is there a next page? |
| `page.hasPrevious` | bool | Is there a previous page? |
| `page.empty` | bool | Does the page have no items? |

This design is inspired by the Spring HATEOAS `PagedModel` structure but without requiring HATEOAS dependency, making it simpler and more portable.

---

## API Reference

Base URL: `http://localhost:8080/api/v1/products`

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/` | List all products (paginated + sortable) |
| `GET` | `/{id}` | Get a single product by ID |
| `POST` | `/` | Create a new product |
| `PUT` | `/{id}` | Update an existing product |
| `DELETE` | `/{id}` | Delete a product |
| `GET` | `/search` | Search with filters (keyword, category, status, price range) |
| `GET` | `/category/{category}` | List products by category |
| `GET` | `/price-range` | List products within a price range |
| `GET` | `/categories` | List all distinct categories |

### Common Pagination Query Parameters

All `GET` list endpoints accept these parameters:

| Parameter | Type | Example | Description |
|---|---|---|---|
| `page` | int | `0` | Page number (0-based) |
| `size` | int | `10` | Items per page (max: 100) |
| `sort` | string | `price,asc` | Sort by field and direction |

### Search-specific Parameters (`/search`)

| Parameter | Type | Example | Description |
|---|---|---|---|
| `keyword` | string | `laptop` | Search in name and description |
| `category` | string | `Electronics` | Filter by category |
| `active` | boolean | `true` | Filter by active status |
| `minPrice` | decimal | `100.00` | Minimum price (inclusive) |
| `maxPrice` | decimal | `2000.00` | Maximum price (inclusive) |

---

## Example Requests & Responses

### 1. Get first page of products (default sort by id)

```
GET /api/v1/products?page=0&size=5
```

```json
{
  "content": [
    {
      "id": 1,
      "name": "Apple MacBook Pro 16\"",
      "description": "M3 Pro chip, 18GB RAM, 512GB SSD",
      "price": 3499.99,
      "category": "Electronics",
      "stock": 30,
      "active": true,
      "createdAt": "2026-03-26T10:00:00",
      "updatedAt": "2026-03-26T10:00:00"
    },
    ...
  ],
  "page": {
    "number": 0,
    "size": 5,
    "totalElements": 35,
    "totalPages": 7,
    "first": true,
    "last": false,
    "hasNext": true,
    "hasPrevious": false,
    "empty": false
  }
}
```

### 2. Sort products by price descending

```
GET /api/v1/products?sort=price,desc&size=3
```

### 3. Multi-field sort: category asc, then price desc

```
GET /api/v1/products?sort=category,asc&sort=price,desc&size=10
```

### 4. Search laptops under 2000 in Electronics

```
GET /api/v1/products/search?keyword=laptop&category=Electronics&maxPrice=2000&sort=price,asc
```

### 5. Get page 2 of Gaming products (page size 3)

```
GET /api/v1/products/category/Gaming?page=1&size=3&sort=name,asc
```

### 6. Products between 500 and 1500

```
GET /api/v1/products/price-range?minPrice=500&maxPrice=1500&sort=price,asc
```

### 7. Create a product

```
POST /api/v1/products
Content-Type: application/json

{
  "name": "Sony WH-1000XM6",
  "description": "Next-gen noise cancelling headphones",
  "price": 399.99,
  "category": "Electronics",
  "stock": 75,
  "active": true
}
```

Response `201 Created`:
```json
{
  "id": 36,
  "name": "Sony WH-1000XM6",
  "price": 399.99,
  ...
}
```

### 8. Error response — invalid sort field

```
GET /api/v1/products?sort=password,asc
```

Response `400 Bad Request`:
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid sort field 'password'. Allowed fields: [id, name, price, category, stock, createdAt, updatedAt]",
  "timestamp": "2026-03-26T10:00:00"
}
```

---

## Swagger UI

Swagger UI is available at:

```
http://localhost:8080/swagger-ui.html
```

The raw OpenAPI JSON spec is at:

```
http://localhost:8080/api-docs
```

All endpoints are documented with:
- Full parameter descriptions and examples
- Request/response schema details
- "Try it out" interactive testing enabled
- HTTP status codes and error schemas documented

---

## H2 Console

The H2 in-memory database console is available at:

```
http://localhost:8080/h2-console
```

Connection settings:
- **JDBC URL:** `jdbc:h2:mem:productdb`
- **Username:** `sa`
- **Password:** *(leave blank)*

Use this to inspect the `PRODUCTS` table and verify data directly with SQL.

---

## Running Tests

```bash
# Run all tests
mvn test

# Run only service tests
mvn test -Dtest=ProductServiceTest

# Run only controller tests
mvn test -Dtest=ProductControllerTest

# Run with full output
mvn test -Dsurefire.useFile=false
```

### Test Summary

| Test Class | Tests | Coverage |
|---|---|---|
| `ProductServiceTest` | 18 | Service layer: all CRUD, pagination, sort validation, search, price range |
| `ProductControllerTest` | 17 | Controller layer: HTTP status codes, request/response mapping, error handling |
| **Total** | **35** | **All passing** |

### Test Architecture

**`ProductServiceTest`** — Pure unit tests with `@ExtendWith(MockitoExtension.class)`:
- No Spring context — extremely fast (~1.5s)
- `ProductRepository` is fully mocked with Mockito
- Tests business logic isolation: sort field whitelist, exception throwing, DTO mapping

**`ProductControllerTest`** — Web layer slice tests with `@WebMvcTest`:
- Loads only the web layer (no DB, no full context)
- Uses `MockMvc` to simulate HTTP requests
- `ProductService` is mocked — tests HTTP status codes, JSON structure, validation

---

## Advantages & Industry Best Practices Applied

### 1. Consistent Response Envelope (`PagedResponse<T>`)
Every paginated endpoint returns the same `PagedResponse<T>` structure. This means frontend/mobile clients write pagination logic once and it works for all endpoints. Contrast this with ad-hoc responses where each endpoint returns different field names (`total_count`, `num_pages`, `meta.pagination`, etc.) — a maintenance and integration nightmare.

### 2. Sort Field Whitelisting
Exposing `Pageable` directly to the URL could allow a client to request `?sort=passwordHash,asc` or craft values that cause unexpected query plans on unindexed columns. The whitelist in `ProductService.validateSortFields()` rejects unknown fields with a clear `400` error — secure by default.

### 3. `@ParameterObject` for Swagger
Using `@ParameterObject` on the `Pageable` argument correctly expands `page`, `size`, and `sort` as individual query parameters in Swagger UI, rather than showing a single opaque object. This makes the API self-documenting and easy to test interactively.

### 4. JPQL-Based Dynamic Search
The `search()` repository method uses JPQL with nullable parameters (`IS NULL OR ...`) to compose a single query that handles any combination of filters. No QueryDSL or Specification setup required. The query is database-agnostic (works on H2, PostgreSQL, MySQL, etc.).

### 5. Zero-Based Page Indexing
Following Google, GitHub, and Spring's convention — page numbering starts at `0`. This is the mathematical standard; `1`-based indexing requires special-casing in code and confuses off-by-one errors.

### 6. Layered Architecture with DTOs
The `Product` entity is never exposed directly. All API inputs go through `ProductRequest` (validated) and all outputs return `ProductResponse`. This decouples the DB schema from the API contract — you can add an internal `password` field to the entity without accidentally leaking it in the JSON response.

### 7. `@Transactional(readOnly = true)` on Service
The service class is marked `readOnly = true` at the class level, with `@Transactional` (without `readOnly`) only on write methods. This allows Hibernate to apply read-only optimisations (skip dirty checking, use snapshot isolation on some DBs) for all query operations.

### 8. RFC-Aligned Error Responses
All errors return a consistent JSON body with `status`, `error`, `message`, `fieldErrors`, and `timestamp`. Field-level validation errors are returned as a map, allowing clients to highlight exactly which field failed. This matches the spirit of [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457).

### 9. Global Exception Handler
A single `@RestControllerAdvice` catches all exceptions — `ResourceNotFoundException`, `MethodArgumentNotValidException`, `IllegalArgumentException`, and the generic fallback. No try/catch blocks pollute controller code.

### 10. Configurable Page Size Limits
`spring.data.web.pageable.max-page-size=100` prevents a client from requesting `?size=100000` and doing a full table scan through the API in a single request.

---

## Scaling to Production

This demo uses H2 and simple patterns that are intentionally easy to understand. Below is a production hardening roadmap:

### Database
| Change | Why |
|---|---|
| Replace H2 with **PostgreSQL** or **MySQL** | Persistent, production-grade, supports full-text indexes |
| Add **indexes** on `category`, `price`, `active`, `created_at` | Pagination with ORDER BY on unindexed columns causes slow filesorts |
| Use **keyset / cursor-based pagination** for deep pages | `LIMIT/OFFSET` degrades as `OFFSET` grows; keyset pagination (`WHERE id > lastSeenId`) is O(1) |

### Performance
| Change | Why |
|---|---|
| Add **Redis caching** for category list and frequently-accessed pages | Avoid DB hits for stable reference data |
| Use **Spring Data Projections** for list views | Fetch only the columns you display in the list, not the full entity graph |
| Enable **second-level cache** (EhCache / Caffeine) | Reduce repeated entity lookups |
| Use **async pagination counts** | `COUNT(*)` on large tables is expensive; estimate or cache it |

### Reliability & Observability
| Change | Why |
|---|---|
| Add **Spring Boot Actuator** | `/health`, `/metrics`, `/info` endpoints for load-balancer and monitoring |
| Add **Micrometer + Prometheus** | Export pagination metrics (response time, page sizes requested) |
| Add **structured logging** with trace IDs | Correlate logs across microservices |
| Add **circuit breaker** (Resilience4j) | Prevent DB overload from cascading failures |

### Security
| Change | Why |
|---|---|
| Add **Spring Security** with JWT or OAuth2 | Authenticate and authorise API consumers |
| Add **rate limiting** (Bucket4j / API Gateway) | Prevent clients from flooding paginated endpoints |
| Enable **HTTPS** / TLS termination | Encrypt data in transit |
| Add **audit logging** for writes | Track who created/updated/deleted which product |

### API Evolution
| Change | Why |
|---|---|
| Use **Spring Data REST** or **HATEOAS** `_links` | Add navigation links (`next`, `prev`, `self`) to the pagination envelope |
| Implement **ETag / Last-Modified** caching headers | Clients skip re-downloading unchanged pages |
| Version via **URL path** (`/api/v2/...`) or **Accept header** | Non-breaking evolution of the API contract |
| Add **GraphQL** layer (Spring for GraphQL) | Let clients declare exactly which fields they need, reducing over-fetching |

### Infrastructure
| Change | Why |
|---|---|
| Package as **Docker container** | Portable, reproducible deployments |
| Deploy on **Kubernetes** with horizontal pod autoscaling | Scale read replicas independently of write nodes |
| Use **read replicas** for paginated GET endpoints | Offload heavy read traffic from the primary DB |
| Add **CDN / edge caching** for public product pages | Cache paginated product catalog responses at the edge |
