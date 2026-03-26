# Implementation Plan: Product Purchase Order with Kafka Integration

**Branch**: `order-service` | **Date**: 2026-03-26 | **Spec**: [specs/product-purchase-order/spec.md](specs/product-purchase-order/spec.md)  
**Input**: Feature specification and Chinz Constitution v1.0.0

## Summary

Implement a product purchase order system with event-driven architecture using Kafka for asynchronous communication between the API tier and order processing service. Users submit purchase requests via REST API, which publishes Kafka events for the order service to consume and create orders. The system demonstrates microservice independence, eventual consistency, and comprehensive observability.

## Technical Context

**Language/Version**: Java 22  
**Primary Dependencies**: 
- Spring Boot 4.1.0-SNAPSHOT
- Spring Data MongoDB (document database)
- Spring Kafka 3.x+
- Spring Cloud (for distributed tracing)
- springdoc-openapi 2.6.0 (API documentation)

**Storage**: 
- MongoDB: `purchase_requests` collection for API tier, `orders` collection for order service
- H2 in-memory for testing

**Testing**: 
- JUnit 5 for unit/integration tests
- Mockito for mocking
- TestContainers with embedded Kafka for integration testing
- SpringBootTest for application context testing

**Target Platform**: 
- Docker containers (Kubernetes-ready)
- Local development with embedded H2 and/or test containers

**Project Type**: Spring Boot microservice (monorepo supporting future multi-service split)

**Performance Goals**: 
- Purchase request submission: <200ms p95 latency
- Event publishing: <50ms p95 latency
- Message processing: <100ms p95 latency per event
- 99.9% availability

**Constraints**: 
- No hardcoded secrets, all external config from environment
- >80% unit test coverage mandatory
- All state changes must emit Kafka events
- No synchronous service-to-service calls for state changes
- All inputs validated via Jakarta Bean Validation

**Scale/Scope**: 
- MVP: 2 primary REST endpoints (submit request, list orders)
- ~8-10K lines of code including tests
- 2 MongoDB collections, 2 Kafka topics

## Constitution Check

**GATE: Must pass before Phase 1 implementation. Re-check after design.**

Per **Chinz Constitution v1.0.0**, verification:

### ✅ Microservice Independence
- **Database Boundaries**: Purchase request and order services maintain separate MongoDB collections under the same service (monorepo during MVP, can split later)
- **No Shared State**: API tier writes to `purchase_requests`, order service writes to `orders` collection
- **Bounded Context**: Clear domain boundaries between purchase request (user API) and order (async processing)
- **Decision**: Single codebase, separate packages (`api/`, `order/`), ready for future microservice split

### ✅ Event-Driven Architecture
- **Kafka Integration**: All state changes (purchase request creation → order creation) via Kafka events
- **Topic Naming**: `order-service.order.submitted` and `order-service.order.created` follow pattern `[service-name].[entity].[verb]`
- **No Sync Calls**: HTTP calls only for reads and health checks
- **Event Schemas**: Defined with versioning support for future evolution

### ✅ REST API Standards
- **Versioning**: All endpoints prefixed `/api/v1/`
- **Resource Naming**: `/purchase-requests`, `/orders` (nouns, plural)
- **HTTP Verbs**: POST (create), GET (list/retrieve)
- **Status Codes**: 201 (created), 400 (validation), 401 (auth), 404 (not found), 500 (error)
- **Error Format**: Standardized `{ "error": "...", "code": "...", "timestamp": "...", "details": [...] }`
- **OpenAPI**: Documented via springdoc-openapi

### ✅ Data Consistency
- **Eventual Consistency Model**: Accepted and documented
  - Purchase request created immediately (HTTP 201)
  - Order created asynchronously after Kafka event processing
  - Interim states expected and handled
- **No Cross-Service DB Queries**: Each service owns its MongoDB collections
- **Saga Pattern**: Not required for MVP (single service), will use if future multi-service transactions needed
- **Conflict Resolution**: Event deduplication by eventId + timestamp

### ✅ Logging & Monitoring
- **Structured Logging**: JSON format with timestamp, service, level, message, traceId, userId, context
- **Distributed Tracing**: X-Trace-ID header propagation via MDC and filters
- **Health Checks**: `/health` endpoint with database and Kafka status
- **Metrics**: Prometheus via Micrometer (request latency, error rate, Kafka lag)
- **No PII Logging**: Sensitive data filtered/redacted

### ✅ Testing Discipline
- **>80% Coverage Required**: Unit tests for all services, controllers, repositories
- **Integration Tests**: MongoDB persistence, Kafka message publishing/consuming with TestContainers
- **Contract Tests**: REST API schema validation, Kafka event schema validation
- **CI/CD**: Automated test execution before merge (GitHub Actions ready)

### ✅ Documentation
- **README**: [docs/product-purchase-order/README.md](docs/product-purchase-order/README.md)
- **API Docs**: OpenAPI/Swagger at `/swagger-ui.html` via springdoc-openapi
- **Data Model**: [docs/product-purchase-order/data-model.md](docs/product-purchase-order/data-model.md)
- **Event Schemas**: [docs/product-purchase-order/events.md](docs/product-purchase-order/events.md)
- **ADRs**: [docs/product-purchase-order/adr/](docs/product-purchase-order/adr/)
- **Runbook**: [docs/product-purchase-order/runbook.md](docs/product-purchase-order/runbook.md)

### ✅ Security
- **Authentication**: JWT tokens required (Spring Security filter chain)
- **Authorization**: RBAC - users access only their own requests/orders
- **Input Validation**: Jakarta Bean Validation on all DTOs
- **Secrets Management**: DB credentials, Kafka URLs from environment variables (`MONGO_URI`, `KAFKA_BROKERS`)
- **Encrypted Communications**: TLS 1.2+ for Kafka, DB connections
- **No Hardcoded Secrets**: Configuration via `application.properties` (environment-based)

## Project Structure

### Documentation (specs + docs)

```text
specs/product-purchase-order/
├── spec.md                          # This feature specification
├── plan.md                          # This file (architecture design)
└── tasks.md                         # Implementation tasks (generated by /speckit.tasks)

docs/product-purchase-order/
├── README.md                        # Service overview and runbook
├── data-model.md                    # MongoDB schema and entity documentation
├── events.md                        # Kafka event contracts and schemas
├── openapi.yaml                     # OpenAPI/Swagger specification
├── adr/
│   ├── 001-event-driven-architecture.md
│   ├── 002-eventual-consistency.md
│   ├── 003-error-handling-and-dlq.md
│   └── 004-idempotent-event-processing.md
└── runbook.md                       # Operational guide and troubleshooting
```

### Source Code (monorepo, single service during MVP)

```text
src/main/java/com/example/chinz/order/
├── api/                             # REST API tier
│   ├── controller/
│   │   ├── PurchaseRequestController.java
│   │   └── OrderController.java
│   ├── dto/
│   │   ├── CreatePurchaseRequestRequest.java
│   │   ├── PurchaseRequestResponse.java
│   │   └── OrderResponse.java
│   └── error/
│       └── ApiErrorHandler.java
├── domain/                          # Core domain entities
│   ├── PurchaseRequest.java
│   ├── Order.java
│   └── OrderStatus.java
├── service/                         # Business logic
│   ├── PurchaseRequestService.java
│   └── OrderService.java
├── repository/                      # Data persistence (MongoDB)
│   ├── PurchaseRequestRepository.java
│   └── OrderRepository.java
├── event/                           # Kafka event integration
│   ├── EventPublisher.java
│   ├── OrderEventConsumer.java
│   └── schema/
│       ├── PurchaseRequestSubmittedEvent.java
│       └── OrderCreatedEvent.java
├── config/                          # Configuration classes
│   ├── KafkaConfig.java
│   ├── MongoConfig.java
│   ├── SecurityConfig.java
│   ├── LoggingConfig.java
│   └── OpenApiConfig.java
├── filter/                          # Filters and interceptors
│   └── TraceIdFilter.java
└── OderServiceApplication.java      # Main Spring Boot entry point

src/main/resources/
├── application.properties           # Default configuration
├── application-dev.properties       # Development profile
├── application-test.properties      # Test profile
├── db/migration/                    # Database migration scripts (if using Flyway)
└── logback-spring.xml              # Logging configuration

src/test/java/com/example/chinz/order/
├── controller/
│   ├── PurchaseRequestControllerTest.java
│   └── OrderControllerTest.java
├── service/
│   ├── PurchaseRequestServiceTest.java
│   └── OrderServiceTest.java
├── repository/
│   ├── PurchaseRequestRepositoryIT.java
│   └── OrderRepositoryIT.java
├── event/
│   ├── OrderEventConsumerIT.java
│   └── EventPublisherIT.java
├── contract/
│   └── ApiContractTest.java
├── fixtures/
│   ├── PurchaseRequestBuilder.java
│   └── OrderBuilder.java
└── config/
    ├── TestConfig.java
    └── EmbeddedKafkaTestConfig.java
```

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                         Chinz Order Service                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │                        API Tier                             │ │
│  │  POST /api/v1/purchase-requests (CreatePurchaseRequestRequest)
│  │  GET  /api/v1/orders                                        │ │
│  │  GET  /api/v1/orders/{orderId}                              │ │
│  │                                                              │ │
│  │  ┌─────────────────────────┐      ┌───────────────────┐   │ │
│  │  │ PurchaseRequest         │      │ Order             │   │ │
│  │  │ Controller              │      │ Controller        │   │ │
│  │  └────────┬────────────────┘      └────────┬──────────┘   │ │
│  │           │                                 │              │ │
│  │           v                                 v              │ │
│  │  ┌────────────────────────┐      ┌───────────────────┐   │ │
│  │  │ PurchaseRequest        │      │ Order             │   │ │
│  │  │ Service                │      │ Service           │   │ │
│  │  │ - validateRequest()    │      │ - getOrder()      │   │ │
│  │  │ - createRequest()      │      │ - listOrders()    │   │ │
│  │  │ - publishEvent()       │      │ - processEvent()  │   │ │
│  │  └────────┬────────────────┘      └────────┬──────────┘   │ │
│  │           │                                 │              │ │
│  └───────────┼─────────────────────────────────┼──────────────┘ │
│              │                                 │                │
│              v                                 v                │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │                    MongoDB                                  │ │
│  │  ┌─────────────────┐         ┌──────────────┐              │ │
│  │  │ purchase_       │         │ orders       │              │ │
│  │  │ requests        │         │ collection   │              │ │
│  │  │ collection      │         │              │              │ │
│  │  └─────────────────┘         └──────────────┘              │ │
│  └────────────────────────────────────────────────────────────┘ │
│                                                                   │
│              ↕ (Publisher/Consumer)                              │
│                                                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │              Apache Kafka (Event Bus)                       │ │
│  │                                                              │ │
│  │  Topics:                                                    │ │
│  │  - order-service.order.submitted                           │ │
│  │  - order-service.order.submitted-dlq                       │ │
│  │  - order-service.order.created                             │ │
│  │                                                              │ │
│  │  ┌─────────────────┐       ┌──────────────────┐           │ │
│  │  │ EventPublisher  │       │ OrderEvent       │           │ │
│  │  │ (Producer)      │       │ Consumer         │           │ │
│  │  │                 │       │ (Listener)       │           │ │
│  │  └─────────────────┘       └──────────────────┘           │ │
│  │                                                              │ │
│  └────────────────────────────────────────────────────────────┘ │
│                                                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │              Observability & Security                       │ │
│  │  - TraceIdFilter (X-Trace-ID propagation)                  │ │
│  │  - SecurityConfig (JWT, RBAC)                              │ │
│  │  - Structured JSON Logging (SLF4J)                         │ │
│  │  - Prometheus Metrics (Micrometer)                         │ │
│  │  - Health Check (/health)                                  │ │
│  └────────────────────────────────────────────────────────────┘ │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────┐
│  Client (User, Admin Panel)     │
│  - REST API client              │
│  - JWT authentication           │
│  - Request/Response JSON        │
└─────────────────────────────────┘
         ↕
    HTTP requests
         ↕
  Chinz Order Service
    (above)
```

## Data Flow: Purchase Request Submission (User Story 1 + 2 + 3)

```
1. Client: POST /api/v1/purchase-requests
   ├─ Header: Authorization: Bearer <JWT>
   └─ Body: {productId: "P123", quantity: 5, ...}

2. PurchaseRequestController
   ├─ Validate JWT (Spring Security)
   ├─ Extract userId from token
   ├─ Validate request schema
   └─ Call PurchaseRequestService.createRequest()

3. PurchaseRequestService
   ├─ Validate business logic (quantity > 0, product exists)
   ├─ Create PurchaseRequest entity (status: SUBMITTED)
   ├─ Save to MongoDB purchase_requests collection
   ├─ Return to controller
   └─ Async: Call EventPublisher.publish()

4. EventPublisher (async, non-blocking)
   ├─ Create PurchaseRequestSubmittedEvent
   ├─ Serialize to JSON
   ├─ Send to Kafka topic: order-service.order.submitted
   ├─ Log structured JSON with traceId
   └─ Handle errors → DLQ

5. HTTP Response to Client
   ├─ Status: 201 Created
   ├─ Body: {id: "PR-123", status: "SUBMITTED", createdAt: "..."}
   └─ (Note: Order NOT yet created - async processing pending)

6. Kafka Broker
   ├─ Persists event on topic: order-service.order.submitted
   └─ Consumer group: order-service-consumer-group reads

7. OrderEventConsumer (@KafkaListener)
   ├─ Receives PurchaseRequestSubmittedEvent
   ├─ Validate event schema
   ├─ Call OrderService.processOrderSubmittedEvent()
   └─ Commit offset on success

8. OrderService
   ├─ Create Order entity (status: PENDING, purchaseRequestId: PR-123)
   ├─ Save to MongoDB orders collection
   ├─ Publish order-service.order.created event
   └─ Structured logging with traceId

9. Eventual Consistency Checkpoint
   ├─ Purchase request exists in purchase_requests collection
   ├─ Order exists in orders collection
   ├─ Both events published to Kafka audit log
   └─ Ready for further processing (shipping, payment, etc.)
```

## Technology Decisions & Rationale

| Decision | Rationale | Alternatives Considered |
|----------|-----------|------------------------|
| **Kafka for async communication** | Decouples API tier from order processing; enables audit trail; supports multiple subscribers | Redis (loses event history), RabbitMQ (less scalable), gRPC (more complex for this use case) |
| **MongoDB for storage** | Schema flexibility for future evolution; independent collections for bounded contexts | PostgreSQL (schema coupling), DynamoDB (vendor lock-in), Firebase (limited control) |
| **H2 in-memory for testing** | Fast test execution, no external dependencies for unit tests | PostgreSQL (slower, requires container), embedded MongoDB (heavyweight), mocks only (lose integration coverage) |
| **Spring Security with JWT** | Standard Java ecosystem, widely adopted, Spring integration | OAuth2 external provider (overkill for MVP), API keys (less secure), no auth (unacceptable) |
| **Spring Data MongoDB** | Reduces boilerplate, automatic repository generation, Spring ecosystem integration | Raw MongoDB driver (verbose), JPA (unsuitable for document db), custom DAOs (reinventing wheel) |
| **TestContainers for Kafka/Mongo integration tests** | Real broker testing, close to production behavior | Embedded in-memory (unrealistic), mocks (miss integration bugs), external test env (slow, flaky) |
| **Structured JSON logging** | Machine-readable, aggregation-friendly (ELK, Datadog), trace ID correlation | Plain text (hard to parse), CSV (rigid schema), custom formats (inconsistent) |

## Error Handling & Resilience

### Producer Error Handling
- Kafka producer configured with:
  - `acks=all` (wait for leader and replicas)
  - `retries=3` with exponential backoff
  - `dead-letter-topic=order-service.order.submitted-dlq` for failed records
- HTTP response returned immediately (eventual consistency)
- Failed publishes logged asynchronously, alerting triggered

### Consumer Error Handling
- Event consumption failure:
  - Log error with traceId and event payload
  - Exponential backoff via Spring Kafka's error handler
  - Move poisoned messages to DLQ after max retries
  - DLQ monitored for processing issues
- Idempotent processing:
  - Deduplication by `eventId + timestamp`
  - Optimistic locking on Order entity (version field)
  - Safe to replay events

### API Error Handling
- Input validation errors: 400 Bad Request with details
- Authentication failures: 401 Unauthorized
- Authorization failures: 403 Forbidden
- Resource not found: 404 Not Found
- Server errors: 500 Internal Server Error with error ID for tracing

## Complexity Tracking

No violations of Chinz Constitution. Design adheres to all 8 principles.

| Principle | Compliance | Notes |
|-----------|-----------|-------|
| Microservice Independence | ✅ Full | Separate collections, no shared DB state |
| Event-Driven Architecture | ✅ Full | Kafka-based async, topic naming pattern |
| REST API Standards | ✅ Full | Versioned endpoints, standard HTTP verbs, OpenAPI |
| Data Consistency | ✅ Full | Eventual consistency model, documented interim states |
| Logging & Monitoring | ✅ Full | Structured JSON, tracing, health checks, metrics |
| Testing Discipline | ✅ Full | >80% coverage requirement, contract tests |
| Documentation | ✅ Full | APIs, data models, events, ADRs, runbook |
| Security | ✅ Full | JWT, RBAC, input validation, no hardcoded secrets |

## Next Steps (Post-MVP)

1. **Kafka Cluster Setup**: Production Kafka cluster with monitoring (beyond embedded for testing)
2. **MongoDB Production**: Replica set for high availability, backup/restore procedures
3. **Service Mesh**: Consider Istio/Linkerd for advanced routing, security policies once services multiply
4. **CQRS Pattern**: Separate read and write models if query complexity grows
5. **Event Sourcing**: Store all events as immutable log for complete audit trail
6. **Service Split**: Separate API tier and order service into independent microservices
7. **Payment Integration**: Add payment service, implement Saga pattern for distributed transactions
8. **Inventory Sync**: Integrate with product service to reserve inventory on order creation

---

**Plan Status**: Ready for Phase 1 implementation  
**Approval**: ✅ Constitution Check passed  
**Tasks**: Generated in [tasks.md](tasks.md)
