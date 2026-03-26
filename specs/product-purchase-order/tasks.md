---
description: "Implementation tasks for Product Purchase Order with Kafka Integration"
---

# Tasks: Product Purchase Order with Kafka Integration

**Input**: Design documents from `/specs/product-purchase-order/`  
**Prerequisites**: plan.md (required), spec.md (required for user stories), data-model.md, events.md, contracts/

**Tests**: Test tasks are REQUIRED per Chinz Constitution (Principle VI: Testing Discipline >80% coverage)

**Organization**: Tasks are grouped by phase and user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story?] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: Which user story this task belongs to (e.g., [US1], [US2], [US3], [US4])
- Include exact file paths in descriptions

## Path Conventions

Single Spring Boot service (ready for future microservice split):
- **Source**: `src/main/java/com/example/chinz/order/`
- **Tests**: `src/test/java/com/example/chinz/order/`
- **Resources**: `src/main/resources/`
- **Documentation**: `docs/product-purchase-order/`, `specs/product-purchase-order/`

---

## Phase 1: Setup & Infrastructure (Shared)

**Purpose**: Project initialization, Kafka/MongoDB configuration, and Chinz Constitution v1.0.0 alignment

**Chinz Alignment**: Database boundaries, Kafka topic naming, API versioning, logging infrastructure

### Package Structure & Build Configuration

- [ ] T001 Create feature module package structure in `src/main/java/com/example/chinz/order/` with subdirectories: `api/`, `service/`, `domain/`, `repository/`, `event/`, `config/`, `filter/`
- [ ] T002 [P] Create test package structure in `src/test/java/com/example/chinz/order/` with subdirectories: `controller/`, `service/`, `repository/`, `event/`, `contract/`, `fixtures/`, `config/`
- [ ] T003 [P] Verify/update Gradle configuration in `build.gradle`:
  - Spring Boot 4.1.0-SNAPSHOT
  - Spring Data MongoDB
  - Spring Kafka
  - Spring Web
  - Spring Validation
  - Spring Actuator
  - springdoc-openapi 2.6.0
  - Lombok
  - JUnit 5, Mockito
  - TestContainers with Kafka support
  - Complete dependencies list in Appendix A
- [ ] T004 [P] Create application properties in `src/main/resources/application.properties`:
  - Port configuration
  - MongoDB connection settings (environment variables)
  - Kafka broker addresses
  - Logging level configuration
  - Profile-specific properties for dev/test
- [ ] T005 [P] Create test-specific properties in `src/main/resources/application-test.properties`:
  - H2 database for testing
  - Embedded Kafka configuration
  - Test logging level (DEBUG for integration tests)

### Kafka Infrastructure Configuration

- [ ] T006 Create Kafka configuration class in `src/main/java/com/example/chinz/order/config/KafkaConfig.java`:
  - Producer configuration: `acks=all`, retries, partitions, replication factor
  - Consumer configuration: group ID `order-service-consumer-group`, offset reset behavior
  - Topic creation beans for `order-service.order.submitted` and `order-service.order.submitted-dlq`
  - Error handling configuration (dead letter queue routing)
  - Documented in code with Constitution references

- [ ] T007 [P] Create Kafka producer component in `src/main/java/com/example/chinz/order/event/EventPublisher.java`:
  - Inject `KafkaTemplate` from Spring Kafka
  - Method: `publishOrderSubmitted(PurchaseRequestSubmittedEvent event)` → sends to `order-service.order.submitted`
  - Method: `publishOrderCreated(OrderCreatedEvent event)` → sends to `order-service.order.created`
  - Async publishing with callback error handling (no blocking)
  - Structured JSON logging with trace ID
  - Returns CompletableFuture for testing

- [ ] T008 [P] Create Kafka consumer listener in `src/main/java/com/example/chinz/order/event/OrderEventConsumer.java`:
  - `@KafkaListener` annotation for topic `order-service.order.submitted`
  - Receives deserialized `PurchaseRequestSubmittedEvent` objects
  - Validates event schema (not null, required fields present)
  - Delegates to `OrderService.processOrderSubmittedEvent(event)`
  - Error handling: logs with trace ID, exponential backoff via error handler
  - Manual offset commit on success

### MongoDB Configuration

- [ ] T009 [P] Create MongoDB configuration in `src/main/java/com/example/chinz/order/config/MongoConfig.java`:
  - MongoDB URI from environment variable or properties
  - Database name configuration
  - Connection pooling settings
  - Index definitions (see T010 below)
  - Documented boundaries: no cross-service queries (Constitution Principle I)

- [ ] T010 [P] Create MongoDB index configuration in `src/main/java/com/example/chinz/order/config/MongoIndexConfig.java`:
  - `purchase_requests` collection: index on `createdAt`, `userId`, `status`
  - `orders` collection: index on `createdAt`, `userId`, `purchaseRequestId`, `status`
  - Indexes defined as `InitializingBean` or in entity `@Document` annotations
  - Include query performance notes in comments

### Logging & Observability Configuration

- [ ] T011 [P] Create logging configuration in `src/main/java/com/example/chinz/order/config/LoggingConfig.java`:
  - Structured JSON logging via Logback (logback-spring.xml)
  - Fields: timestamp, service (order-service), level, logger, message, traceId, userId, context
  - MDC (Mapped Diagnostic Context) setup for trace ID propagation
  - Async appender for high-volume logging
  - No PII or secrets in logs (redaction patterns)
  - Document Constitution Principle V requirements in code

- [ ] T012 [P] Create `src/main/resources/logback-spring.xml`:
  - Console appender with JSON layout (logstash-logback-encoder or similar)
  - Fields include: `[@timestamp](https://example.com)`, `level`, `logger_name`, `message`, `traceId`, `userId`, `exception` (if applicable)
  - Async appender queue size, discard policy for overflow
  - Example logged JSON in comments for reference

- [ ] T013 [P] Create trace ID filter in `src/main/java/com/example/chinz/order/filter/TraceIdFilter.java`:
  - Implements `OncePerRequestFilter` or `Filter`
  - On request: Generate or extract X-Trace-ID header
  - Put trace ID in MDC: `MDC.put("traceId", traceId)`
  - Add to response header: `response.setHeader("X-Trace-ID", traceId)`
  - On completion: `MDC.clear()`
  - Register filter in Spring configuration
  - Document propagation across async calls

- [ ] T014 [P] Create Prometheus metrics configuration in `src/main/java/com/example/chinz/order/config/MetricsConfig.java`:
  - Register MeterRegistry for custom metrics
  - Metrics: request count/latency by endpoint, error rate, Kafka lag, database connection pool
  - Configure Prometheus scrape endpoint (`/actuator/prometheus`)
  - Name metrics following Prometheus conventions (eg `orders_submitted_total`, `purchase_request_create_seconds`)

### Security Configuration

- [ ] T015 [P] Create security configuration in `src/main/java/com/example/chinz/order/config/SecurityConfig.java`:
  - Spring Security with JWT token validation
  - Require authentication for all `/api/v1/**` endpoints
  - Allow public access to `/health`, `/actuator/prometheus`
  - CORS configuration if frontend from different origin
  - RBAC setup: extract user ID from JWT for authorization checks
  - Document Constitution Principle VIII (Security)

- [ ] T016 [P] Create JWT utility class in `src/main/java/com/example/chinz/order/security/JwtTokenProvider.java`:
  - Method: `extractUserId(String token)` → returns user ID from JWT claims
  - Method: `validateToken(String token)` → returns boolean (valid/invalid)
  - Throw `JwtException` on validation failure
  - Use `io.jsonwebtoken:jjwt` or Spring Security's JWT support
  - Configured with secret from environment variable

- [ ] T017 [P] Create input validation configuration in `src/main/java/com/example/chinz/order/validation/ValidationConfig.java`:
  - Enable Jakarta Bean Validation (`@Valid` annotations)
  - Create `ConstraintViolationException` handler in `/config/ApiExceptionHandler.java`
  - Return 400 Bad Request with constraint violation details
  - Example: `{ "error": "Validation failed", "code": "VALIDATION_ERROR", "details": ["quantity must be positive", ...] }`

### OpenAPI / Swagger Configuration

- [ ] T018 [P] Create OpenAPI configuration in `src/main/java/com/example/chinz/order/config/OpenApiConfig.java`:
  - Configure `springdoc-openapi` with SpringBoot Info (title: "Order Service", version: "1.0.0")
  - Swagger UI at `/swagger-ui.html`
  - Include API versioning note: "All endpoints prefixed /api/v1/"
  - Define security scheme: JWT Bearer token
  - Set API info from application properties
  - Generate `docs/product-purchase-order/openapi.yaml` on build (or manually generate)

### Health & Readiness Checks

- [ ] T019 [P] Configure Spring Actuator in `application.properties`:
  - `/health` endpoint enabled
  - `/health/ready` for readiness probe
  - Include database and Kafka broker status
  - Custom `HealthIndicator` for MongoDB availability

- [ ] T020 [P] Create custom health indicator in `src/main/java/com/example/chinz/order/health/KafkaHealthIndicator.java`:
  - Extends `AbstractHealthIndicator`
  - Check Kafka broker connectivity (admin client)
  - Return UP if brokers responsive, DOWN otherwise
  - Timeout of 5 seconds to avoid hanging health checks

**Constitution Gate**: Verify at this point:
- ✅ Database isolation (no cross-service queries)
- ✅ Kafka topics named per pattern
- ✅ All configuration externalized (no hardcoded secrets)
- ✅ Logging structure defined
- ✅ API versioning in place

---

## Phase 2: Security & Observability (Blocking Prerequisites)

**Purpose**: Security controls and observability infrastructure MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No feature work can begin until this phase is complete

### Error Handling & API Response Standards

- [ ] T021 Create standardized error handler in `src/main/java/com/example/chinz/order/api/error/ApiErrorHandler.java`:
  - Global `@ExceptionHandler` for:
    - `MethodArgumentNotValidException` → 400 with validation errors
    - `JwtException` / `AuthenticationException` → 401 Unauthorized
    - `AccessDeniedException` → 403 Forbidden
    - `EntityNotFoundException` → 404 Not Found
    - `Exception` → 500 Internal Server Error
  - Response format: 
    ```json
    {
      "error": "User message",
      "code": "ERROR_CODE",
      "timestamp": "2026-03-26T10:30:00Z",
      "traceId": "UUID-from-MDC",
      "details": ["field1 error", "field2 error"] // only for validation errors
    }
    ```
  - Log all errors with trace ID and context

- [ ] T022 [P] Create custom exceptions in `src/main/java/com/example/chinz/order/exception/`:
  - `ValidationException` extends `RuntimeException` (400)
  - `UnauthorizedException` extends `RuntimeException` (401)
  - `ForbiddenException` extends `RuntimeException` (403)
  - `ResourceNotFoundException` extends `RuntimeException` (404)
  - Each includes error code and user-friendly message

### Base Entity & Repository

- [ ] T023 [P] Create base entity class in `src/main/java/com/example/chinz/order/domain/BaseEntity.java`:
  - Fields: `id` (ObjectId), `createdAt` (Instant), `updatedAt` (Instant), `version` (for optimistic locking)
  - Annotations: `@Document` (for MongoDB), `@Getter`, `@Setter` (Lombok)
  - Override `toString()` without sensitive fields
  - Pre-save: Set `createdAt` and `updatedAt` automatically

- [ ] T024 [P] Create base MongoDB repository in `src/main/java/com/example/chinz/order/repository/BaseRepository.java`:
  - Extends `MongoRepository<T, String>`
  - Methods: `findByUserId(String userId)`, `findByStatus(String status)` (common queries)
  - Document pagination and sorting patterns for subclasses

### Authentication & Authorization Framework

- [ ] T025 Create authentication filter in `src/main/java/com/example/chinz/order/security/JwtAuthenticationFilter.java`:
  - Implements `OncePerRequestFilter`
  - Extract JWT from `Authorization: Bearer <token>` header
  - Validate token via `JwtTokenProvider`
  - Create `UsernamePasswordAuthenticationToken` with userId and ROLE_USER
  - Set in `SecurityContextHolder`
  - Throw `JwtException` on invalid token

- [ ] T026 [P] Create user context utility in `src/main/java/com/example/chinz/order/security/UserContext.java`:
  - Static method: `getCurrentUserId()` → extract from `SecurityContextHolder`
  - Static method: `getCurrentUserRoles()` → extract roles from JWT
  - Throw `UnauthorizedException` if not authenticated
  - Used in services to enforce RBAC (user access only own data)

- [ ] T027 [P] Create authorization annotation in `src/main/java/com/example/chinz/order/security/RequiresUserRole.java`:
  - Custom `@RequiresUserRole` annotation for controller methods
  - AOP aspect to check role and userId from request path/body
  - Throw `ForbiddenException` if user lacks permission

### Testing Infrastructure Foundation

- [ ] T028 [P] Create test configuration in `src/test/java/com/example/chinz/order/config/TestConfig.java`:
  - Spring Boot test configuration with embedded Kafka, H2 database
  - `@TestConfiguration` for Kafka broker setup
  - MongoDb: Use embedded MongoDB (TestContainers) or in-memory H2 mock
  - Initialize test data fixtures
  - Mock JWT provider with fixed test token

- [ ] T029 [P] Create JWT test utility in `src/test/java/com/example/chinz/order/util/JwtTestUtil.java`:
  - Method: `generateTestToken(String userId)` → valid JWT for testing
  - Method: `generateInvalidToken()` → malformed JWT for testing
  - Method: `generateExpiredToken()` → expired JWT for testing
  - Used in all controller tests for authentication

- [ ] T030 [P] Create test builders in `src/test/java/com/example/chinz/order/fixtures/`:
  - `PurchaseRequestBuilder.java` → fluent builder for test instances
  - `OrderBuilder.java` → fluent builder for test instances
  - `PurchaseRequestDtoBuilder.java` → fluent builder for request DTOs
  - Used in unit and integration tests for readability

- [ ] T031 [P] Create contract test base in `src/test/java/com/example/chinz/order/contract/ContractTestBase.java`:
  - `@SpringBootTest` with `MockMvc`
  - Helper methods: `performPost()`, `performGet()`, `assertStatusCode()`, `assertJsonSchema()`
  - Set Authorization header with test JWT
  - Include MDC utilities for trace ID assertion in logs

**Checkpoint**: Foundation ready - user story implementation can now begin. Verify:
- ✅ All errors handled with standard format
- ✅ No secrets in code (all from environment)
- ✅ All endpoints protected with JWT
- ✅ Logging structure verified with test
- ✅ Kafka and MongoDB connectivity verified in health checks

---

## Phase 3: User Story 1 - Submit Product Purchase Request (P1) 🎯 MVP

**Goal**: Enable users to submit product purchase requests via REST API with validation, persistence, and event publishing

**Independent Test**: 
- POST request to `/api/v1/purchase-requests` creates a new request
- User receives 201 Created with request ID
- Request persisted in MongoDB with status "SUBMITTED"
- Validation errors return 400 Bad Request

### Tests for User Story 1 (REQUIRED)

> **NOTE: Write these tests FIRST, ensure they FAIL before implementation**

- [ ] T032 [P] [US1] Unit tests for `PurchaseRequestService` in `src/test/java/com/example/chinz/order/service/PurchaseRequestServiceTest.java`:
  - Test: `createRequest_ValidInput_Success()` → service returns PurchaseRequestResponse
  - Test: `createRequest_NegativeQuantity_ThrowsValidationException()`
  - Test: `createRequest_NullProductId_ThrowsValidationException()`
  - Test: `createRequest_PublishesEvent()` → verify EventPublisher.publishOrderSubmitted() called
  - Test: `createRequest_SetsCorrectUserId()` → userId extracted from UserContext
  - >80% coverage of PurchaseRequestService class
  - Mocked: `PurchaseRequestRepository`, `EventPublisher`, `UserContext`

- [ ] T033 [P] [US1] Unit tests for `PurchaseRequestController` in `src/test/java/com/example/chinz/order/controller/PurchaseRequestControllerTest.java`:
  - Test: `submitRequest_ValidRequest_Returns201()` → status 201, Location header
  - Test: `submitRequest_InvalidQuantity_Returns400()` → validation error response format
  - Test: `submitRequest_NoAuthToken_Returns401()` → security filter blocks
  - Test: `submitRequest_UserIdMismatch_Returns403()` → authorization check
  - >80% coverage of controller public methods
  - Mocked: `PurchaseRequestService`

- [ ] T034 [P] [US1] Integration tests for MongoDB persistence in `src/test/java/com/example/chinz/order/repository/PurchaseRequestRepositoryIT.java`:
  - Test: `savePurchaseRequest_ValidEntity_Persisted()` → find by ID returns same entity
  - Test: `findByUserId_ReturnsOnlyUserRequests()` → isolation between users
  - Test: `updatedTimestampOnSave()` → `updatedAt` field set automatically
  - Use real MongoDB (TestContainers or embedded) or H2 mock
  - >80% coverage of repository queries

- [ ] T035 [P] [US1] Contract tests for `/api/v1/purchase-requests` endpoint in `src/test/java/com/example/chinz/order/contract/PurchaseRequestContractTest.java`:
  - Test: `POST /api/v1/purchase-requests` returns schema matching OpenAPI spec
  - Test: Response includes fields: `id`, `status` (="SUBMITTED"), `createdAt`, `userId`
  - Test: 400 response includes fields: `error`, `code` (="VALIDATION_ERROR"), `details` array
  - Validate against JSON Schema defined in OpenAPI
  - Extends `ContractTestBase`

- [ ] T036 [P] [US1] Integration tests for Kafka event publishing in `src/test/java/com/example/chinz/order/event/EventPublisherIT.java`:
  - Test: `publishOrderSubmitted_ValidEvent_SentToKafka()` → message received on topic
  - Test: `publishOrderSubmitted_EventContainsAllFields()` → verify event structure
  - Test: `publishOrderSubmitted_ErrorHandling()` → failed publish logged, no exception thrown
  - Use embedded Kafka from TestContainers or spring-kafka-test
  - Verify offset committed on success

### Implementation for User Story 1

- [ ] T037 [P] [US1] Create domain entity in `src/main/java/com/example/chinz/order/domain/PurchaseRequest.java`:
  - Fields: `id` (ObjectId), `productId` (required), `quantity` (positive), `userId` (from JWT), `status` (SUBMITTED/CANCELLED), `createdAt`, `updatedAt`, `version` (optimistic locking)
  - Annotations: `@Document(collection = "purchase_requests")`, `@Getter`, `@Setter`, `@Builder` (Lombok)
  - Validation: `@NotBlank("Product ID required")`, `@Positive("Quantity must be positive")`
  - Constructor validation in `@PersistenceConstructor`
  - Custom `toString()` excluding userId/productId for safe logging when needed

- [ ] T038 [P] [US1] Create Spring Data repository in `src/main/java/com/example/chinz/order/repository/PurchaseRequestRepository.java`:
  - Extends `MongoRepository<PurchaseRequest, String>`
  - Method: `List<PurchaseRequest> findByUserIdOrderByCreatedAtDesc(String userId)` → get user's requests with pagination
  - Method: `Optional<PurchaseRequest> findByIdAndUserId(String id, String userId)` → RBAC safety
  - Index definitions for queries (in MongoIndexConfig or annotations)

- [ ] T039 [US1] Create service layer in `src/main/java/com/example/chinz/order/service/PurchaseRequestService.java`:
  - Method: `createRequest(CreatePurchaseRequestRequest request) → PurchaseRequestResponse`
    - Extract userId from `UserContext.getCurrentUserId()`
    - Validate request (quantity > 0, productId not null/empty)
    - Create PurchaseRequest entity with status "SUBMITTED"
    - Save to repository
    - Return PurchaseRequestResponse (id, status, createdAt)
    - Async: `eventPublisher.publishOrderSubmitted(...)` (non-blocking)
  - Method: `getPurchaseRequest(String requestId) → PurchaseRequestResponse`
    - Verify ownership (userId matches)
    - Return response or throw ResourceNotFoundException

- [ ] T040 [P] [US1] Create request DTO in `src/main/java/com/example/chinz/order/api/dto/CreatePurchaseRequestRequest.java`:
  - Fields: `productId` (String, required), `quantity` (Integer, required)
  - Validation: `@NotBlank`, `@Positive`
  - Annotations: `@Getter`, `@Setter`, `@Builder` (Lombok)
  - Comment: userId extracted from JWT, not in request body

- [ ] T041 [P] [US1] Create response DTO in `src/main/java/com/example/chinz/order/api/dto/PurchaseRequestResponse.java`:
  - Fields: `id`, `status`, `productId`, `quantity`, `createdAt`, `updatedAt`
  - Annotations: `@Getter`, `@Setter`, `@Builder` (Lombok)
  - Note: userId NOT included in response (user can infer from JWT)

- [ ] T042 [US1] Create REST controller in `src/main/java/com/example/chinz/order/api/controller/PurchaseRequestController.java`:
  - Endpoint: `POST /api/v1/purchase-requests`
    - Request: `CreatePurchaseRequestRequest` (body, @Valid)
    - Response: 201 Created with `PurchaseRequestResponse`
    - Location header: `/api/v1/purchase-requests/{id}`
    - Authorization required (JWT in Authorization header)
    - User can only submit requests for themselves
  - Endpoint: `GET /api/v1/purchase-requests/{id}`
    - Response: 200 OK with `PurchaseRequestResponse`
    - Returns 404 if not found or user doesn't own
  - Inject: `PurchaseRequestService`
  - Decorated with `@RestController`, `@RequestMapping("/api/v1/purchase-requests")`
  - Documented: Swagger/OpenAPI annotations (@Operation, @ApiResponse, etc.)

- [ ] T043 [US1] Create Kafka event class in `src/main/java/com/example/chinz/order/event/schema/PurchaseRequestSubmittedEvent.java`:
  - Fields: `eventId` (UUID), `eventVersion` (1), `timestamp` (Instant), `sourceService` ("order-service"), `purchaseRequestId`, `productId`, `quantity`, `userId`
  - Annotations: `@Getter`, `@Setter`, `@Builder`, `@JsonSerialize`/`@JsonDeserialize`
  - All-fields constructor for deserialization
  - JSON schema documented in `docs/product-purchase-order/events.md`

- [ ] T044 [US1] Add logging to `PurchaseRequestService`:
  - Log on request creation: `logger.info("Purchase request created", structuredLogMap)`
    - Fields: traceId (from MDC), userId, productId, quantity, requestId
  - Log on event publish: `logger.debug("Order event published", ...)`
  - Log on error: `logger.error("Failed to publish event", exception, structuredLogMap)`
  - Use SLF4J, structured map conversion for JSON output

- [ ] T045 [US1] Update OpenAPI documentation in `docs/product-purchase-order/openapi.yaml` (or generate via swagger-ui):
  - Document `POST /api/v1/purchase-requests`: request schema, response schema, error responses
  - Document `GET /api/v1/purchase-requests/{id}`: response schema, error responses (401, 403, 404)
  - Include example requests/responses
  - Note API version: v1
  - Security scheme: Bearer JWT

**Checkpoint**: At this point, User Story 1 should be fully functional:
- ✅ REST endpoint accepts purchase requests
- ✅ Validation enforced (quantity > 0, productId required)
- ✅ Returned 201 Created with request ID
- ✅ Data persisted in MongoDB
- ✅ Kafka event published (EventPublisher called async)
- ✅ >80% unit test coverage
- ✅ Endpoint secured with JWT
- ✅ Contract tests validate response structure
- ✅ All logging includes trace ID
- ✅ OpenAPI documentation generated

---

## Phase 4: User Story 2 - Publish Order Event to Kafka (P1) 🎯 MVP

**Goal**: Ensure Kafka events are reliably published when purchase requests are submitted

**Independent Test**:
- When a purchase request is created, a Kafka message appears on topic `order-service.order.submitted`
- Event contains all required fields (purchaseRequestId, productId, quantity, userId)
- Failed publishes are routed to dead letter queue

### Tests for User Story 2 (REQUIRED)

> **NOTE: Tests in T035 and T036 from US1 already cover event publishing. These tests verify reliability and DLQ handling.**

- [ ] T046 [P] [US2] Integration tests for Kafka DLQ handling in `src/test/java/com/example/chinz/order/event/KafkaDLQIT.java`:
  - Test: `publishEvent_ProducerFailure_RoutesToDLQ()` → simulate producer error, verify message in DLQ
  - Test: `consumeEvent_InvalidSchema_RoutesToDLQ()` → invalid event structure
  - Test: `dlqMessage_Includes_OriginalPayload_AndErrorInfo()` → DLQ includes cause of failure
  - Use embedded Kafka with topic configuration for DLQ
  - Verify DLQ topic name: `order-service.order.submitted-dlq`

- [ ] T047 [P] [US2] Contract tests for event schema in `src/test/java/com/example/chinz/order/contract/EventSchemaContractTest.java`:
  - Test: `publishOrderSubmitted_EventMatchesJsonSchema()` → validate against schema
  - Test: `allEventsIncludeRequiredFields()` → eventId, eventVersion, timestamp, sourceService
  - Test: `orderSubmittedEvent_IncludesOrderFields()` → purchaseRequestId, productId, quantity, userId
  - Load JSON schema from `docs/product-purchase-order/events.md` or schema file
  - Use json-schema-validator library for validation

- [ ] T048 [P] [US2] Load testing for event publishing in `src/test/java/com/example/chinz/order/event/EventPublisherLoadTest.java`:
  - Test: `publishEvent_Under_100_Events_Per_Second()` → latency <50ms p95
  - Simulate concurrent requests (10 threads, 100 events each)
  - Measure publish latency and success rate
  - Optional: Only run if performance tests requested

### Implementation for User Story 2

All core event publishing code implemented in US1 (T007, T008). This phase ensures reliability:

- [ ] T049 [US2] Implement Kafka producer error handling in `src/main/java/com/example/chinz/order/event/EventPublisher.java`:
  - Configure `ProducerConfig.ACKS_CONFIG = "all"` (all replicas ack)
  - Configure `ProducerConfig.RETRIES_CONFIG = 3` with exponential backoff
  - Add `ProducerCallback` to handle success/failure:
    ```java
    template.send(topic, event)
      .whenComplete((result, exception) -> {
        if (exception != null) {
          logger.error("Event publish failed", structuredMap);
        } else {
          logger.debug("Event published", structuredMap);
        }
      });
    ```
  - No exception thrown on failure (fire-and-forget), error logged asynchronously
  - Include traceId in error logs

- [ ] T050 [P] [US2] Configure Kafka dead letter queue in `src/main/java/com/example/chinz/order/config/KafkaConfig.java`:
  - Topic `order-service.order.submitted-dlq` created with adequate retention
  - Producer template configured with error handler routing to DLQ
  - DLQ monitored for failures (alerts configured)
  - Document DLQ processing procedure in docs/product-purchase-order/runbook.md

- [ ] T051 [P] [US2] Implement event versioning in `src/main/java/com/example/chinz/order/event/schema/PurchaseRequestSubmittedEvent.java`:
  - Add field: `eventVersion` (currently 1)
  - Document versioning strategy in code comments
  - If schema changes, increment version and maintain backward compatibility
  - Consumer can handle v1 and v2 (future upgrade scenario)

- [ ] T052 [P] [US2] Create event schema documentation in `docs/product-purchase-order/events.md`:
  - Topic: `order-service.order.submitted`
  - Event structure (JSON Schema):
    ```json
    {
      "eventId": "UUID",
      "eventVersion": 1,
      "timestamp": "ISO-8601",
      "sourceService": "order-service",
      "purchaseRequestId": "string",
      "productId": "string",
      "quantity": "number (positive)",
      "userId": "string"
    }
    ```
  - Example JSON payload
  - Retention policy: 7 days
  - Partitions: 3, Replication factor: 1 (dev), 3 (prod)
  - DLQ topic and retention

- [ ] T053 [US2] Add event publishing metrics in `src/main/java/com/example/chinz/order/event/EventPublisher.java`:
  - Counter: `orders_submitted_total` → increment on successful publish
  - Counter: `events_failed_total` → increment on failure
  - Timer: `event_publish_latency_seconds` → record publish duration
  - Include tag: `event_type=order_submitted`
  - Exposed on `/actuator/prometheus`

- [ ] T054 [US2] Create Architecture Decision Record in `docs/product-purchase-order/adr/001-event-driven-architecture.md`:
  - Decision: Use Kafka for async event publishing instead of sync REST calls
  - Rationale: Decoupling, audit trail, supports multiple subscribers
  - Consequences: Eventual consistency, complexity in ordering
  - Trace ID propagation strategy documented

**Checkpoint**: At this point, User Stories 1 & 2 should work together:
- ✅ Purchase request creation publishes Kafka event
- ✅ Kafka broker receives event on correct topic
- ✅ Event schema validated
- ✅ Failed publishes route to DLQ and are logged
- ✅ Metrics track event publishing rate and latency
- ✅ Integration tests verify end-to-end

---

## Phase 5: User Story 3 - Consume Order Event and Place Order (P1) 🎯 MVP

**Goal**: Enable the order service to asynchronously consume submission events and create orders

**Independent Test**:
- Kafka message on `order-service.order.submitted` triggers order creation
- Order entity created in MongoDB with status "PENDING"
- Multiple messages processed without duplication (idempotent)

### Tests for User Story 3 (REQUIRED)

> **NOTE: Write these tests FIRST, ensure they FAIL before implementation**

- [ ] T055 [P] [US3] Unit tests for `OrderService` in `src/test/java/com/example/chinz/order/service/OrderServiceTest.java`:
  - Test: `processOrderSubmitted_ValidEvent_CreatesOrder()` → order saved with PENDING status
  - Test: `processOrderSubmitted_DuplicateEventId_NoNewOrder()` → idempotency check
  - Test: `processOrderSubmitted_InvalidSchema_LogsError()` → bad event handled
  - Test: `processOrderSubmitted_PublishesOrderCreatedEvent()` → verify secondary event
  - >80% coverage of OrderService
  - Mocked: `OrderRepository`, `EventPublisher`, Kafka listener context

- [ ] T056 [P] [US3] Integration tests for order persistence in `src/test/java/com/example/chinz/order/repository/OrderRepositoryIT.java`:
  - Test: `saveOrder_ValidEntity_Persisted()` → find by ID returns order
  - Test: `findByUserId_OrdersByCreatedAtDesc()` → sorted results
  - Test: `versionField_IncrementedOnUpdate()` → optimistic locking version
  - Test: `byPurchaseRequestId_FindsCorrespondingOrder()` → relationship query
  - Use real MongoDB or H2 mock
  - >80% coverage

- [ ] T057 [P] [US3] Integration tests for Kafka consumer in `src/test/java/com/example/chinz/order/event/OrderEventConsumerIT.java`:
  - Test: `processKafkaEvent_ValidMessage_CreatesOrder()` → message consumed, order created
  - Test: `processKafkaEvent_InvalidSchema_LogsError()` → schema validation fails
  - Test: `processKafkaEvent_DatabaseError_RetryWithBackoff()` → exponential backoff triggered
  - Test: `processKafkaEvent_MaxRetriesExceeded_SendsToDLQ()` → eventually routes to DLQ
  - Publish test events to embedded Kafka, verify order creation
  - Assert offset committed on success

- [ ] T058 [P] [US3] Contract tests for order creation in `src/test/java/com/example/chinz/order/contract/OrderCreatedEventContractTest.java`:
  - Test: `orderCreatedEvent_MatchesJsonSchema()` → schema validation
  - Test: `orderCreatedEvent_IncludesAllRequiredFields()` → orderId, purchaseRequestId, status, etc.
  - Validate event structure that will be consumed by downstream services

### Implementation for User Story 3

- [ ] T059 [P] [US3] Create Order domain entity in `src/main/java/com/example/chinz/order/domain/Order.java`:
  - Fields: `id`, `purchaseRequestId`, `productId`, `quantity`, `userId`, `status` (PENDING/CONFIRMED/SHIPPED/DELIVERED/CANCELLED), `createdAt`, `updatedAt`, `version`
  - Annotations: `@Document(collection = "orders")`, `@Getter`, `@Setter`, `@Builder`, `@Version` (for optimistic locking)
  - Validation: quantity > 0, status in enum
  - Constructor required for `@PersistenceConstructor`
  - Enum: `OrderStatus { PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED }`

- [ ] T060 [P] [US3] Create Order repository in `src/main/java/com/example/chinz/order/repository/OrderRepository.java`:
  - Extends `MongoRepository<Order, String>`
  - Method: `findByUserIdOrderByCreatedAtDesc(String userId)` → pagination support
  - Method: `Optional<Order> findByIdAndUserId(String id, String userId)` → RBAC
  - Method: `Optional<Order> findByPurchaseRequestId(String purchaseRequestId)` → event deduplication
  - Method: `List<Order> findByStatus(String status)` → tracking orders by state

- [ ] T061 [US3] Create OrderService business logic in `src/main/java/com/example/chinz/order/service/OrderService.java`:
  - Method: `processOrderSubmittedEvent(PurchaseRequestSubmittedEvent event) → void`
    - Extract event fields: purchaseRequestId, productId, quantity, userId, eventId
    - Check idempotency: `Optional<Order> existing = repository.findByPurchaseRequestId(purchaseRequestId)`
    - If exists: Log deduplication, return (idempotent)
    - Create Order: status = PENDING, version = 1
    - Save to repository
    - Async: `eventPublisher.publishOrderCreated(...)` (fire-and-forget)
    - Catch exceptions, log with trace ID
  - Method: `getOrder(String orderId) → OrderResponse`
    - Verify user ownership
    - Return response
  - Method: `listOrders(String userId, pageable) → Page<OrderResponse>`
    - Query by userId, sorted by createdAt desc

- [ ] T062 [P] [US3] Create Kafka event schema for order.created in `src/main/java/com/example/chinz/order/event/schema/OrderCreatedEvent.java`:
  - Fields: `eventId`, `eventVersion`, `timestamp`, `sourceService`, `orderId`, `purchaseRequestId`, `productId`, `quantity`, `userId`, `status`
  - Annotations: `@Getter`, `@Setter`, `@Builder`, `@JsonSerialize`/`@JsonDeserialize`
  - All-fields constructor for deserialization

- [ ] T063 [P] [US3] Implement idempotent event processing in `src/main/java/com/example/chinz/order/event/OrderEventConsumer.java`:
  - Use event deduplication: `eventId + timestamp` as composite key
  - Store processed event IDs in `ProcessedEvents` collection (TTL 24 hours)
  - On consumption: Check if eventId exists in ProcessedEvents
  - If exists: Log deduplication, skip processing
  - If new: Process and record in ProcessedEvents

- [ ] T064 [US3] Implement error handling in Kafka consumer in `src/main/java/com/example/chinz/order/event/OrderEventConsumer.java`:
  - If `processOrderSubmittedEvent()` throws exception:
    - Log error with traceId, eventId, original message
    - Trigger exponential backoff via `SeekToCurrentErrorHandler`
    - After max retries (3), send to DLQ topic: `order-service.order.submitted-dlq`
  - No exception propagates (handler catches)
  - Manual offset commit on success only

- [ ] T065 [P] [US3] Update Kafka configuration for consumer error handling in `src/main/java/com/example/chinz/order/config/KafkaConfig.java`:
  - Add `CommonErrorHandler` bean:
    ```java
    @Bean
    public CommonErrorHandler errorHandler() {
      var handler = new DefaultErrorHandler();
      handler.setBackOffFunction(exponentialBackOff()); 
      handler.addNotRecoverable(ValidationException.class);
      return handler;
    }
    ```
  - DLQ forwarding on max retries
  - Exponential backoff: 1s, 2s, 4s, ...

- [ ] T066 [P] [US3] Create order response DTO in `src/main/java/com/example/chinz/order/api/dto/OrderResponse.java`:
  - Fields: `id`, `purchaseRequestId`, `productId`, `quantity`, `status`, `createdAt`, `updatedAt`
  - Annotations: `@Getter`, `@Setter`, `@Builder` (Lombok)
  - userId NOT included in response

- [ ] T067 [US3] Add logging to `OrderService`:
  - Log on event received: `logger.info("Order event received", structuredMap)` (traceId, eventId, purchaseRequestId)
  - Log on order created: `logger.info("Order created", structuredMap)` (orderId, status, userId)
  - Log on deduplication: `logger.warn("Duplicate event detected", structuredMap)` (eventId)
  - Log on error: `logger.error("Event processing failed", exception, structuredMap)`

- [ ] T068 [US3] Create error handling ADR in `docs/product-purchase-order/adr/003-error-handling-and-dlq.md`:
  - Decision: Use exponential backoff + DLQ for failed message processing
  - Rationale: Handles transient failures, prevents poison messages
  - DLQ monitoring and manual intervention procedure

- [ ] T069 [US3] Create idempotency documentation in `docs/product-purchase-order/adr/004-idempotent-event-processing.md`:
  - Decision: Deduplication by eventId + timestamp
  - Alternative rejected: Version vectors (too complex)
  - ProcessedEvents collection with TTL cleanup
  - Example scenario: Consumer crashes after processing but before commit

**Checkpoint**: At this point, complete MVP (US1 + US2 + US3) is functional:
- ✅ User submits purchase request → REST API accepts
- ✅ Kafka event published asynchronously
- ✅ Consumer processes event from Kafka
- ✅ Order created in MongoDB
- ✅ Idempotent processing (duplicates ignored)
- ✅ Error handling with exponential backoff + DLQ
- ✅ All logging includes trace ID
- ✅ >80% test coverage for all layers
- ✅ Data flow: User → API → Kafka → Consumer → DB
- ✅ Ready for integration/E2E testing

**MVP MILESTONE**: Deploy only Phase 3-5 to staging for user validation

---

## Phase 6: User Story 4 - Retrieve Order Status (P2)

**Goal**: Enable users to query their orders and track status

**Independent Test**:
- GET `/api/v1/orders` returns list of user's orders with pagination
- GET `/api/v1/orders/{id}` returns single order details
- Non-existent orders return 404

### Tests for User Story 4 (OPTIONAL - included for completeness)

- [ ] T070 [P] [US4] Unit tests for order retrieval in `src/test/java/com/example/chinz/order/service/OrderServiceTest.java`:
  - Test: `getOrder_ExistingOrder_ReturnsResponse()` → same order returned
  - Test: `getOrder_NonExistentOrder_ThrowsNotFoundException()`
  - Test: `getOrder_DifferentUser_ThrowsForbiddenException()` → RBAC check
  - Test: `listOrders_ReturnsOnlyUserOrders()` → filtered by userId
  - Test: `listOrders_SortedByCreatedAtDesc()` → order and pagination

- [ ] T071 [P] [US4] Controller tests in `src/test/java/com/example/chinz/order/controller/OrderControllerTest.java`:
  - Test: `getOrder_ExistingOrder_Returns200()`
  - Test: `getOrder_NonExistentOrder_Returns404()`
  - Test: `getOrder_UnauthorizedUser_Returns403()`
  - Test: `listOrders_Returns200WithPaginatedResults()`
  - Test: `listOrders_WithPagination_LimitResults()`

- [ ] T072 [P] [US4] Contract tests for order retrieval endpoints in `src/test/java/com/example/chinz/order/contract/OrderControllerContractTest.java`:
  - Test: `getOrder_ResponseMatchesOpenAPISchema()`
  - Test: `listOrders_ResponseMatchesOpenAPISchema()`

### Implementation for User Story 4

- [ ] T073 [P] [US4] Create order retrieval methods in `OrderService` (enhanced from T061):
  - Method: `getOrder(String orderId) → OrderResponse`
    - Verify user ownership via `OrderRepository.findByIdAndUserId()`
    - Return response or throw ResourceNotFoundException
  - Method: `listOrders(String userId, Pageable pageable) → Page<OrderResponse>`
    - Query: `repository.findByUserIdOrderByCreatedAtDesc(userId, pageable)`
    - Map to OrderResponse DTOs
    - Return Page with total count, page number

- [ ] T074 [P] [US4] Create OrderController in `src/main/java/com/example/chinz/order/api/controller/OrderController.java`:
  - Endpoint: `GET /api/v1/orders`
    - Query params: `page` (default 0), `size` (default 10)
    - Response: 200 OK with paginated list
    - Decorated: `@GetMapping`, `@RequestParam`, paging annotations
  - Endpoint: `GET /api/v1/orders/{id}`
    - Response: 200 OK with OrderResponse, 404 if not found, 403 if not owner
    - Decorated: `@GetMapping("{id}")`, `@PathVariable`
  - Authorization required for all endpoints

- [ ] T075 [P] [US4] Add pagination DTO in `src/main/java/com/example/chinz/order/api/dto/OrderListResponse.java`:
  - Fields: `content` (List<OrderResponse>), `page`, `size`, `totalElements`, `totalPages`
  - Metadata for pagination UI

- [ ] T076 [US4] Update OpenAPI documentation:
  - Document `GET /api/v1/orders` with pagination parameters
  - Document `GET /api/v1/orders/{id}` with path parameter
  - Response schemas, example payloads

**Checkpoint**: User Story 4 complete:
- ✅ GET endpoints retrieve orders
- ✅ Pagination works
- ✅ RBAC enforced (can only see own orders)
- ✅ 404 for non-existent, 403 for unauthorized
- ✅ OpenAPI documented

---

## Phase 7: Documentation & Polish

**Purpose**: Complete documentation, cross-service concerns, and quality gates

### Data Model & Event Schema Documentation

- [ ] T077 Create comprehensive data model documentation in `docs/product-purchase-order/data-model.md`:
  - MongoDB collections schema:
    - `purchase_requests`: fields, types, indexes, example document
    - `orders`: fields, types, indexes, example document
  - Entity relationships diagram (Mermaid or ASCII)
  - Indexes created and queries they support
  - Scale estimates (document size, expected growth)

- [ ] T078 [P] Create Kafka event contracts in `docs/product-purchase-order/events.md`:
  - Topics: `order-service.order.submitted`, `order-service.order.created`, `order-service.order.submitted-dlq`
  - Event schemas (JSON Schema definitions)
  - Example payloads for each event
  - Topic configuration (partitions, retention, compression)
  - Consumer group settings
  - Monitoring and alerting thresholds

### Architecture & Decision Records

- [ ] T079 [P] Create ADRs in `docs/product-purchase-order/adr/`:
  - ADR 001: Event-Driven Architecture (why Kafka over sync calls)
  - ADR 002: Eventual Consistency Model (interim states, trade-offs)
  - ADR 003: Error Handling & DLQ (exponential backoff strategy)
  - ADR 004: Idempotent Event Processing (deduplication approach)
  - Each ADR: Context, Decision, Consequences, Alternatives

### Operational Documentation

- [ ] T080 Create runbook in `docs/product-purchase-order/runbook.md`:
  - Local development setup (Kafka, MongoDB, running the service)
  - Common troubleshooting scenarios:
    - High Kafka consumer lag
    - Messages stuck in DLQ
    - MongoDB connection errors
  - Monitoring dashboard setup
  - Alert thresholds and response playbooks
  - Log analysis tips (using trace ID)
  - Performance benchmarks

- [ ] T081 [P] Create health check documentation in `docs/product-purchase-order/health.md`:
  - `/health` endpoint checks: database, Kafka connectivity
  - `/health/ready` readiness probe (deployment use)
  - Metrics endpoints: `/actuator/prometheus`
  - Key metrics to monitor (latency, error rate, lag)

- [ ] T082 [P] Create API usage guide in `docs/product-purchase-order/api-guide.md`:
  - Authentication (JWT token acquisition, format)
  - Example CURL/Python requests
  - Error response handling
  - Pagination usage
  - Idempotency best practices
  - Rate limits (if applicable)

### Testing & Quality Gates

- [ ] T083 Verify >80% test coverage:
  - Run: `./gradlew test jacocoTestReport`
  - Check coverage report: `build/reports/jacoco/test/html/index.html`
  - Target coverage per class: >80% (excluding getters/setters, enums)
  - Coverage by module:
    - Controllers: >80%
    - Services: >85%
    - Repositories: >75%
    - Events: >80%
  - If below target, add tests

- [ ] T084 [P] Run security scanning:
  - Dependency check: `./gradlew dependencyCheck`
  - OWASP Top 10 violations assessed
  - No hardcoded secrets found (scan with TruffleHog or similar)
  - API supports HTTPS (TLS 1.2+), no plaintext endpoints
  - Input validation on all endpoints verified

- [ ] T085 [P] Code quality checks:
  - Lint: `./gradlew checkstyleMain` (or equivalent)
  - Format: `./gradlew formatting` (ensure consistent style)
  - No warnings suppressed without justification
  - Logging is structured (no println, System.out)

- [ ] T086 Run integration test suite:
  - `./gradlew integrationTest`
  - All integration tests pass
  - Test containers properly cleaned up after tests
  - No flaky tests (run 3x to verify)

- [ ] T087 [P] Contract tests validate API compatibility:
  - OpenAPI schema tests pass
  - Kafka event schemas validated
  - No breaking changes to existing endpoints

### Documentation in Code

- [ ] T088 [P] Add Javadoc comments:
  - All public classes: describe purpose, primary responsibilities
  - All public methods: describe parameters, return value, exceptions, example usage
  - Complex business logic: explain "why" not just "what"
  - Event schemas: document required fields and example JSON

- [ ] T089 [P] Add inline comments for complexity:
  - Idempotency logic: explain deduplication strategy
  - Error handling: explain fallback and DLQ routing
  - Optimistic locking: explain version conflict resolution
  - Eventual consistency: explain timing and state transition

- [ ] T090 Create CHANGELOG.md:
  - Record feature implementation
  - API changes (if any breaking changes, deprecation path)
  - Known limitations
  - Future enhancements

### README & Quick Start

- [ ] T091 Create comprehensive README in `docs/product-purchase-order/README.md`:
  - Service overview: what this service does, bounded context
  - Architecture diagram (from plan.md)
  - Technology stack
  - Getting started (build, run locally)
  - Testing instructions
  - Deployment to production
  - Contributing guidelines
  - Links to detailed documentation

- [ ] T092 [P] Create quickstart guide in `docs/product-purchase-order/quickstart.md`:
  - Step 1: Start Kafka and MongoDB (Docker commands)
  - Step 2: Build and run service (`./gradlew bootRun`)
  - Step 3: Submit purchase request (CURL example)
  - Step 4: Verify order created (query API)
  - Step 5: Check metrics dashboard (point to Prometheus)
  - Troubleshooting section

### Final Quality Gates

- [ ] T093 Verify Constitution compliance one final time:
  - ✅ Microservice Independence: No cross-service DB queries, clear boundaries
  - ✅ Event-Driven Architecture: All state changes via Kafka
  - ✅ REST API Standards: Versioned (v1), correct HTTP verbs, standard error format
  - ✅ Data Consistency: Eventual consistency documented, interim states handled
  - ✅ Logging & Monitoring: Structured JSON, trace ID propagation, health checks, metrics
  - ✅ Testing Discipline: >80% coverage, contract tests, integration tests
  - ✅ Documentation: APIs, data models, ADRs, runbooks, code comments
  - ✅ Security: JWT auth, RBAC, input validation, no hardcoded secrets

- [ ] T094 Run full test suite:
  - Unit tests: `./gradlew test`
  - Integration tests: `./gradlew integrationTest`
  - Contract tests: included in above
  - All pass, no flaky tests
  - Coverage report generated

- [ ] T095 Build and verify Docker image (if containerized):
  - `./gradlew bootBuildImage`
  - Image runs with embedded H2 or configured MongoDB
  - Health check responds
  - Logs output to stdout in JSON format

- [ ] T096 [P] Final documentation review:
  - README complete and accurate
  - API guide has working examples
  - Data model documented
  - Event schemas documented
  - ADRs complete with rationale
  - Runbook covers common issues
  - All code has Javadoc
  - No broken links in documentation

**Checkpoint**: Feature complete and production-ready:
- ✅ All 4 user stories implemented
- ✅ >80% test coverage (unit, integration, contract)
- ✅ Zero security vulnerabilities
- ✅ Comprehensive documentation
- ✅ Constitution compliance verified
- ✅ Ready for staging/production deployment

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: No dependencies - start immediately
- **Phase 2 (Security & Observability)**: Prerequisite for all user stories - BLOCKS Phase 3+
- **Phase 3 (US1)**: Depends on Phase 2 completion
- **Phase 4 (US2)**: Depends on Phase 3 (requires PurchaseRequestService and Kafka setup)
- **Phase 5 (US3)**: Depends on Phase 4 (requires Kafka producer and OrderEventConsumer setup)
- **Phase 6 (US4)**: Independent of US2-3, depends only on Phase 2
- **Phase 7 (Documentation)**: Depends on all user stories complete

### User Story Dependencies

- **User Story 1 (P1)**: After Phase 2 → can start immediately
- **User Story 2 (P1)**: After US1 → tightly coupled (event publishing from US1)
- **User Story 3 (P1)**: After US2 → depends on Kafka setup and consumer
- **User Story 4 (P2)**: After Phase 2 → independent of US2-3 (just queries, no state changes)

### Within Each User Story Phase

1. **Tests First**: Write and run unit tests (should FAIL)
2. **DTOs & Entities**: Create data structures
3. **Repository/Persistence**: Implement data access
4. **Service Layer**: Business logic
5. **Controller/Event Handler**: API or message handling
6. **Integration Tests**: Verify end-to-end
7. **Documentation**: Add to OpenAPI, ADRs, etc.

### Parallel Opportunities

**Setup Phase (Phase 1)**:
- T001-T005: Package structure, build config, properties (parallel)
- T006: Kafka configuration (depends on T003 build)
- T007-T008: Producer and consumer (parallel, both depend on T006)
- T009-T010: MongoDB config and indexes (parallel)
- T011-T014: Logging setup (parallel)
- T015-T017: Security setup (parallel)
- T018-T020: OpenAPI and health (parallel)

**Security & Observability Phase (Phase 2)**:
- T021-T022: Error handling (sequential)
- T023-T024: Base entity and repo (parallel)
- T025-T027: Auth and RBAC (sequential T025 → T026-T027 parallel)
- T028-T031: Testing infrastructure (parallel)

**User Story 1 (Phase 3)**:
- T032-T036: Tests (parallel within same layer, then dependency order)
- T037-T042: Implementation (sequential within story)
- T043-T045: Kafka events and docs (all parallel)

**User Story 2 (Phase 4)**:
- T046-T048: Additional tests (parallel)
- T049-T054: Reliability and metrics (parallel)

**User Story 3 (Phase 5)**:
- T055-T058: Tests (parallel)
- T059-T069: Implementation (mostly parallel except where noted)

**User Story 4 (Phase 6)**:
- T070-T072: Tests (parallel)
- T073-T076: Implementation (mostly parallel)

**Documentation (Phase 7)**:
- T077-T082: All documentation can be parallel
- T083-T090: Quality checks (parallel)
- T091-T096: Final verification (sequential)

---

## Parallel Example: Full MVP Implementation (4 developers, 2 weeks)

```
Week 1 - Setup & Foundational:
  Team:
    Developer A: Phase 1 (Setup & Infrastructure)
    Developer B: Phase 2 (Security & Observability)
    Both wait for Phases 1 & 2 to complete (~3-4 hours each)

Week 1 Afternoon - User Stories (can proceed in parallel):
  Developer A: Phase 3 - User Story 1 (Purchase Request API)
    - Tests (T032-T036)
    - Implementation (T037-T045)
    - Est. 4-5 hours
  
  Developer B: Phase 5 - User Story 3 (Order Consumer)
    - Tests (T055-T058)
    - Implementation (T059-T069)
    - Depends on US1 Kafka setup, parallel with Phase 4
    - Est. 4-5 hours
  
  Developer C: Phase 6 - User Story 4 (Order Retrieval)
    - Tests (T070-T072)
    - Implementation (T073-T076)
    - Independent, parallel with US1/US3
    - Est. 2-3 hours

Week 1 End: Phase 1, 2, 3, 4 (mostly), 6 complete

Week 2 - Finalization:
  Developer A: Phase 4 finalization + initial Phase 7
    - Kafka reliability tests (T046-T048)
    - DLQ configuration (T049-T050)
    - Event schema docs (T052-T053)
    - ADRs (T054)
    - Est. 3-4 hours
  
  Developer B + C: Phase 7 - Documentation & Polish
    - Data model docs (T077)
    - Event contracts (T078)
    - ADRs (T079)
    - Operaional docs (T080-T082)
    - Tests & quality (T083-T090)
    - README & quickstart (T091-T092)
    - Final verification (T093-T096)
    - Est. 6-8 hours parallel

Result: Complete MVP with >80% coverage + full documentation in ~2 weeks (96 hours team effort)
```

---

## Implementation Strategy

### MVP First (Recommended)

1. ✅ Complete Phase 1: Setup (4 hours)
2. ✅ Complete Phase 2: Security & Observability (4 hours)
3. ✅ Complete Phase 3-5: User Stories 1-3 (12-14 hours)
4. **STOP and VALIDATE**: Smoke test end-to-end
   - Sample curl: `curl -X POST http://localhost:8081/api/v1/purchase-requests -H "Authorization: Bearer <jwt>" -d '{"productId":"P1","quantity":5}'`
   - Expected: 201 Created with request ID
   - Verify order appears in DB after consumer processes event
5. 🚀 **Deploy to staging** → gather user feedback
6. Complete Phase 6: User Story 4 (2-3 hours) - add on based on feedback
7. Complete Phase 7: Documentation (5-6 hours)

**MVP Timeline**: 16-18 hours (core 3 user stories + Phase 7)

### Incremental Delivery

1. **Sprint 1** (1 week): Phase 1-2 + User Story 1
   - Users can submit purchase requests via REST API
   - Data persisted in MongoDB
   - Deploy: User feedback on API design

2. **Sprint 2** (1 week): User Stories 2-3
   - Kafka event publishing working
   - Order service consumes and places orders
   - Deploy: Validate async processing works
   - Production metric: customer can track order creation latency

3. **Sprint 3** (1 week): User Story 4 + Polish
   - Order retrieval endpoints
   - Full documentation
   - Performance optimizations
   - Deploy: Feature complete to production

### Team Formation Strategies

**Solo Developer** (4 weeks):
- Week 1: Phase 1-2
- Week 2: Phase 3-4
- Week 3: Phase 5-6
- Week 4: Phase 7

**Pair Programming** (2 weeks):
- Week 1: Phase 1-2 + Phase 3-4 (one person each task)
- Week 2: Phase 5-6 + Phase 7 (collaborative)

**4-Person Team** (2 weeks, as shown above)

---

## Appendix A: Build Configuration

### Gradle Dependencies (build.gradle)

```gradle
// Existing in project, verify:
implementation 'org.springframework.boot:spring-boot-starter-web'
implementation 'org.springframework.boot:spring-boot-starter-data-mongodb'
implementation 'org.springframework.boot:spring-boot-starter-kafka'
implementation 'org.springframework.boot:spring-boot-starter-validation'
implementation 'org.springframework.boot:spring-boot-starter-actuator'

// Swagger/OpenAPI
implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0'

// Utilities
compileOnly 'org.projectlombok:lombok'
annotationProcessor 'org.projectlombok:lombok'

// Test
testImplementation 'org.springframework.boot:spring-boot-starter-test'
testImplementation 'org.springframework.kafka:spring-kafka-test'
testImplementation 'org.testcontainers:testcontainers:1.19.0'
testImplementation 'org.testcontainers:testcontainers-kafka:1.19.0'
testImplementation 'org.testcontainers:testcontainers-mongodb:1.19.0'
testImplementation 'org.mockito:mockito-core:5.2.0'
testImplementation 'io.jsonwebtoken:jjwt-api:0.12.3'
testImplementation 'io.jsonwebtoken:jjwt-impl:0.12.3'
testImplementation 'io.jsonwebtoken:jjwt-jackson:0.12.3'

// JWT for production
implementation 'io.jsonwebtoken:jjwt-api:0.12.3'
runtimeOnly 'io.jsonwebtoken:jjwt-impl:0.12.3'
runtimeOnly 'io.jsonwebtoken:jjwt-jackson:0.12.3'

// Metrics
implementation 'io.micrometer:micrometer-core'
implementation 'io.micrometer:micrometer-registry-prometheus'

// JSON schema validation for tests
testImplementation 'com.networknt:json-schema-validator:1.0.74'

// Logging
implementation 'net.logstash.logback:logstash-logback-encoder:7.3'
```

---

## Appendix B: Test Checklist

- [ ] All unit test files created and >80% coverage
- [ ] All integration test files created and passing
- [ ] All contract test files created and passing
- [ ] No test warnings (ensure @ExtendWith, proper setup/teardown)
- [ ] Tests run in CI/CD pipeline successfully
- [ ] Code coverage report generated and reviewed
- [ ] Flaky test check: Run integration tests 3x, all pass consistently
- [ ] Performance assumptions verified (latency <200ms p95)

---

## Appendix C: Security Checklist

- [ ] No hardcoded secrets in code (checked by scanning tool)
- [ ] All secrets from environment variables
- [ ] JWT token validation on all `/api/v1/**` endpoints
- [ ] RBAC enforced: users can only access own data
- [ ] Input validation on all DTOs
- [ ] Error responses do not leak sensitive information
- [ ] No PII logged (names, IDs, etc. redacted)
- [ ] TLS 1.2+ enforced for inter-service communication
- [ ] Dependency vulnerability scan passed (OWASP)

---

## Appendix D: Testing Profile Setup

Create `src/test/java/com/example/chinz/order/config/EmbeddedKafkaTestConfig.java`:

```java
@TestConfiguration
public class EmbeddedKafkaTestConfig {
  
  @Bean
  public static EmbeddedKafkaBroker embeddedKafka() {
    return new EmbeddedKafkaBroker(1, true, "order-service.order.submitted");
  }
  
  @Bean
  public static KafkaTemplate<String, String> testKafkaTemplate(
      EmbeddedKafkaBroker broker) {
    var configs = new HashMap<String, Object>();
    configs.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString());
    return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(configs));
  }
}
```

---

**Status**: ✅ Complete Task List Generated  
**Total Tasks**: 96 (spanning 7 phases)  
**Estimated Effort**: 20-25 hours (solo) | 12-16 hours (pair) | 8-10 hours (4-person team)  
**MVP Scope**: Phase 1-5 (US1-3) = 14-18 hours  
**Full Scope**: Phase 1-7 (all user stories) = 20-25 hours  
**Test Coverage Target**: >80% mandatory per Chinz Constitution  
**Documentation**: Comprehensive (spec, plan, API, ADRs, runbook, quickstart)

---

**Next Steps**:
1. Review tasks.md with team
2. Assign tasks based on team capacity and skills
3. Start Phase 1 & 2 in parallel (shared infrastructure)
4. Proceed to user story implementation in priority order
5. Deploy MVP after Phase 1-5 completion
6. Complete Phase 7 documentation in parallel with polish work
