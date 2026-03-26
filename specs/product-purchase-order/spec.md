---
title: Product Purchase Order with Kafka Integration
status: active
priority: P1
tags: [order-service, kafka, microservice, event-driven]
---

# Product Purchase Order Feature Specification

## Overview

The Product Purchase Order feature enables users to submit product purchase requests through a REST API. When a purchase request is submitted, an event is published to Kafka for asynchronous order processing. The order service consumes these events and places orders in the system, tracking order state with eventual consistency across services.

This feature demonstrates **Event-Driven Architecture** (Principle II) and **Microservice Independence** (Principle I) following the Chinz Constitution v1.0.0.

## User Stories

### User Story 1 (P1): Submit Product Purchase Request
**Priority**: Critical - MVP  
**Complexity**: Medium

**As a** user  
**I want to** submit a product purchase request with product details and quantity  
**So that** I can initiate the order processing workflow

**Acceptance Criteria**:
- User can POST a purchase request to `/api/v1/purchase-requests` with product ID, quantity, and user info
- Request is validated for completeness and data integrity (non-empty product ID, positive quantity)
- Valid requests return 201 Created with purchase request ID
- Invalid requests return 400 Bad Request with validation error details
- Purchase request is persisted immediately with status "SUBMITTED"
- Endpoint is authenticated (JWT required) and user can only submit requests for themselves
- Response includes request ID, timestamp, and status

**Definition of Done**:
- REST endpoint implemented with validation
- >80% unit test coverage for controller and service
- Contract tests validate request/response schema compliance
- Endpoint documented in OpenAPI/Swagger
- No hardcoded secrets or PII in logs

### User Story 2 (P1): Publish Order Event to Kafka
**Priority**: Critical - MVP  
**Complexity**: High

**As a** system  
**I want to** publish an order event to Kafka when a purchase request is submitted  
**So that** other services can asynchronously consume and process the order

**Acceptance Criteria**:
- When purchase request is successfully created, a Kafka event is published to topic `order-service.order.submitted`
- Event includes: purchase request ID, product ID, quantity, user ID, timestamp, request version
- Event schema validates against JSON Schema before publishing
- Event publishing does NOT block the HTTP response (fire-and-forget or async callback)
- Failed event publishing is logged with structured JSON including trace ID
- Kafka producer configuration includes retries and error handling
- Dead letter queue is configured for failed messages on topic `order-service.order.submitted-dlq`

**Definition of Done**:
- Kafka producer implemented with Spring Kafka
- Event schema documented in `docs/product-purchase-order/events.md`
- Integration tests verify event publishing (embedded Kafka)
- >80% coverage for event publishing logic
- Topic naming follows Chinz pattern: `[service-name].[entity].[verb]`

### User Story 3 (P1): Consume Order Event and Place Order
**Priority**: Critical - MVP  
**Complexity**: High

**As a** order service  
**I want to** consume order submission events from Kafka  
**So that** I can asynchronously process orders without coupling to the API tier

**Acceptance Criteria**:
- Kafka consumer subscribes to topic `order-service.order.submitted`
- Consumer creates an Order entity with status "PENDING" when event is received
- Order includes: purchase request ID, product ID, quantity, user ID, created timestamp, version
- Order persistence uses optimistic locking with version field to prevent conflicts
- Consumer handles schema compatibility (backward compatibility for event schema changes)
- Failed message processing triggers exponential backoff and eventually routes to DLQ
- Consumer group ID is `order-service-consumer-group`
- Consumer tracking uses Kafka offsets, no manual state management
- All state changes trigger subsequent Kafka events (e.g., `order-service.order.created`)

**Definition of Done**:
- Kafka consumer implemented with Spring Kafka `@KafkaListener`
- Order entity and repository implemented
- >80% unit test coverage for consumer and service
- Integration tests verify message consumption and order persistence
- Contract tests validate event schema compatibility
- Eventual consistency handling documented in ADR

### User Story 4 (P2): Retrieve Order Status
**Priority**: High  
**Complexity**: Low

**As a** user  
**I want to** retrieve the status of my placed orders  
**So that** I can track order progress

**Acceptance Criteria**:
- User can GET `/api/v1/orders/{orderId}` to retrieve a single order
- User can GET `/api/v1/orders` to list all their orders with pagination
- Response includes order ID, product ID, quantity, status, created/updated timestamps
- Only authenticated users can retrieve their own orders (RBAC enforcement)
- Non-existent orders return 404 Not Found
- List endpoint supports pagination with `page` and `size` query parameters

**Definition of Done**:
- REST endpoints implemented with authorization
- >80% unit test coverage
- Contract tests validate response schema
- Documented in OpenAPI/Swagger

## Technical Requirements

### Kafka Integration
- **Topic Naming**: Follow pattern `[service-name].[entity].[verb]`
  - Primary topic: `order-service.order.submitted`
  - Dead letter queue: `order-service.order.submitted-dlq`
  - Secondary event: `order-service.order.created`

- **Event Schema**: JSON-based with versioning support
  - All events include: `eventId`, `eventVersion`, `timestamp`, `sourceService`
  - Purchase request event includes: `purchaseRequestId`, `productId`, `quantity`, `userId`
  - Order event includes: `orderId`, `purchaseRequestId`, `productId`, `quantity`, `userId`, `status`

- **Reliability**: 
  - Producer: `acks=all`, retries configured, dead letter queue enabled
  - Consumer: Manual offset management recommended, exponential backoff on failures
  - Event publishing is async, does not block HTTP response

### REST API Standards (Principle III)
- **Versioning**: All endpoints prefixed with `/api/v1/`
- **Resource Naming**: `/purchase-requests`, `/orders` (nouns, plural)
- **HTTP Verbs**: POST (create), GET (retrieve), PUT/PATCH (update), DELETE (delete)
- **Status Codes**: 201 (created), 400 (validation error), 401 (unauthorized), 403 (forbidden), 404 (not found), 500 (server error)
- **Error Format**: 
  ```json
  {
    "error": "Validation failed",
    "code": "VALIDATION_ERROR",
    "timestamp": "2026-03-26T10:30:00Z",
    "details": ["Product ID is required", "Quantity must be positive"]
  }
  ```
- **Documentation**: OpenAPI 3.0 specification with examples

### Database & Data Consistency (Principle IV)
- **Storage**: MongoDB collections for `purchase_requests` and `orders`
- **Isolation**: Each entity is independent; no cross-entity queries from other services
- **Consistency Model**: Eventual consistency accepted
  - Purchase request created immediately (HTTP 201)
  - Order created asynchronously after Kafka event processing
  - Interim state: purchase request exists, order does not yet
  
- **State Tracking**: 
  - Purchase request states: SUBMITTED, CANCELLED
  - Order states: PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED

### Security (Principle VIII)
- **Authentication**: JWT tokens required for all endpoints
- **Authorization**: Users can only access their own purchase requests and orders (RBAC)
- **Input Validation**: All inputs validated with Jakarta Bean Validation
- **Secrets**: Database credentials and Kafka broker URLs from environment variables
- **Logging**: No PII or sensitive data logged; include trace ID for debugging

### Logging & Monitoring (Principle V)
- **Structured Logging**: JSON format with fields: timestamp, service, level, message, traceId, userId, context
- **Distributed Tracing**: X-Trace-ID header propagated across services
- **Health Check**: `/health` endpoint reports database and Kafka connectivity
- **Metrics**: 
  - Request latency (p50, p95, p99)
  - Error rate by endpoint
  - Kafka consumer lag
  - Purchase request submission rate

### Testing (Principle VI)
- **Unit Tests**: >80% coverage for all services and controllers
- **Integration Tests**: Database persistence, Kafka message publishing/consuming
- **Contract Tests**: REST API schema validation, Kafka event schema validation
- **Test Database**: H2 in-memory database for testing
- **Test Kafka**: TestContainers with embedded Kafka for integration tests

### Documentation (Principle VII)
- **API Documentation**: OpenAPI/Swagger specs in `docs/product-purchase-order/openapi.yaml`
- **Data Model**: MongoDB schema documentation in `docs/product-purchase-order/data-model.md`
- **Event Contracts**: Kafka event schemas in `docs/product-purchase-order/events.md`
- **Architecture Decisions**: ADRs in `docs/product-purchase-order/adr/`
- **Runbook**: Operational guide in `docs/product-purchase-order/runbook.md`

## Out of Scope (Future Enhancements)

- Order modification or cancellation after submission
- Payment processing integration
- Shipping and delivery tracking
- Customer notifications (email/SMS)
- Order analytics and reporting
- Multi-currency support
- Inventory management integration

## Risks & Mitigations

| Risk | Impact | Mitigation |
|------|--------|-----------|
| Kafka broker unavailability | Events not published/consumed | Circuit breaker pattern, fallback to DLQ, monitoring/alerting |
| Event schema breaking changes | Consumer crashes | Event versioning, backward compatibility testing, schema registry |
| Data inconsistency between services | Orders partially created | Saga pattern with compensating transactions documented |
| Duplicate event processing | Orders created twice | Idempotent event handlers, deduplication by eventId+timestamp |
| PII accidentally logged | Security breach | Input validation, log redaction, periodic log audits |

## Dependencies

- **Existing Services**: User service (for authentication), Product service (for product info)
- **Kafka Cluster**: Available and configured (default: localhost:9092)
- **MongoDB**: Available and configured (default: localhost:27017)
- **OpenAPI Documentation**: springdoc-openapi 2.6.0 already configured

## Success Metrics

1. **Functional**: All user story acceptance criteria met
2. **Quality**: >80% test coverage, zero security vulnerabilities
3. **Performance**: 
   - Purchase request submission: <200ms p95 latency
   - Order event publishing: <50ms p95 latency
   - Kafka consumer processing: <100ms p95 latency per event
4. **Reliability**: Zero data loss, <0.1% error rate under normal operations

## Timeline

- **Phase 1-2 (Setup & Security)**: 3-4 hours (shared project infrastructure)
- **Phase 3 (User Stories 1-3, MVP)**: 8-10 hours
- **Phase 4 (User Story 4, Retrieval)**: 2-3 hours
- **Phase 5 (Polish & Documentation)**: 2-3 hours

**Total**: ~15-20 hours for complete feature with >80% test coverage and full documentation
