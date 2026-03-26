# Example Feature - Comprehensive Guide

## Overview

The **Example Feature** implements a production-ready REST API for entity management with event-driven architecture, supporting CRUD operations, async processing, and analytics aggregation.

### Key Features
- **REST API**: Full CRUD operations with pagination and filtering
- **Event-Driven**: Domain events published to Kafka for async processing
- **Eventual Consistency**: Handles distributed system challenges
- **Security**: JWT authentication and role-based access control
- **Observability**: Structured logging, distributed tracing, metrics
- **Analytics**: Read-optimized projections for reporting

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Client/Consumer                         │
└───────────────────────┬─────────────────────────────────────┘
                        │ HTTP
                        ▼
┌─────────────────────────────────────────────────────────────┐
│                 REST API (ExampleEntityController)          │
│  GET/POST/PUT/DELETE /api/v1/example-entities              │
└──────────────────────┬───────────────────────┬──────────────┘
                       │                       │
                       ▼                       ▼
        ┌──────────────────────┐    ┌────────────────────┐
        │  ExampleEntityService │   │ InputValidator     │
        │  (Business Logic)     │   │ (RBAC, JWT)        │
        └──────────┬───────────┘    └────────────────────┘
                   │
         ┌─────────┴─────────┐
         ▼                   ▼
    ┌─────────────┐    ┌─────────────┐
    │  MongoDB    │    │   Kafka     │
    │  (Write)    │    │  (Events)   │
    └─────────────┘    └──────┬──────┘
                               │
                ┌──────────────┼──────────────┐
                ▼              ▼              ▼
           ┌────────┐    ┌────────┐    ┌─────────┐
           │ Event  │    │Event   │    │DLQ      │
           │Created │    │Updated │    │Handler  │
           └────────┘    └────────┘    └─────────┘
                │
                └──────────────┬──────────────┐
                               ▼              ▼
                        ┌──────────────┐   ┌─────────┐
                        │Analytics     │   │Logging  │
                        │Projection    │   │System   │
                        └──────────────┘   └─────────┘
```

## Technology Stack

### Core Framework
- **Java 22**: Latest LTS with modern language features
- **Spring Boot 4.1**: Microservice framework
- **Spring Security**: JWT-based auth and RBAC
- **Spring Data MongoDB**: Data access layer

### Infrastructure
- **MongoDB**: Document database for flexible schema
- **Apache Kafka**: Event streaming platform
- **Prometheus**: Metrics collection
- **Spring Actuator**: Health checks and observability

### Testing
- **JUnit 5**: Testing framework
- **Mockito**: Mocking framework
- **TestContainers**: Embedded services (Kafka, MongoDB)
- **Spring Test**: Integration testing

## Installation & Setup

### Prerequisites
- Java 22 or later
- MongoDB 6.0+
- Apache Kafka 3.5+
- Gradle 8.0+

### Development Setup

1. **Clone and build the project**:
   ```bash
   cd chinz
   ./gradlew clean build
   ```

2. **Start MongoDB and Kafka**:
   ```bash
   # MongoDB
   docker run -d -p 27017:27017 --name mongodb mongo:latest

   # Kafka (with Docker Compose or local installation)
   docker run -d -p 9092:9092 -e KAFKA_AUTO_CREATE_TOPICS_ENABLE=true confluentinc/cp-kafka:latest
   ```

3. **Run the application**:
   ```bash
   ./gradlew bootRun --args='--spring.profiles.active=examplefeature'
   ```

4. **Access the API**:
   - Swagger UI: http://localhost:8080/swagger-ui.html
   - API Docs: http://localhost:8080/v3/api-docs

### Docker Deployment

```dockerfile
FROM openjdk:22-jdk-slim
COPY build/libs/chinz-*.jar app.jar
ENV SPRING_PROFILES_ACTIVE=examplefeature
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Deploy with Docker Compose:
```bash
docker-compose up -d
```

## Configuration Options

### Application Properties

```properties
# MongoDB
spring.data.mongodb.uri=mongodb://localhost:27017/chinz-db

# Kafka
spring.kafka.bootstrap-servers=localhost:9092

# JWT
app.security.jwt.secret=your-256-bit-secret-key
app.security.jwt.expiration=86400000  # 24 hours

# Logging
logging.level.com.example.chinz.examplefeature=DEBUG

# Actuator
management.endpoints.web.exposure.include=health,info,metrics,prometheus
```

### Feature Flags

Control feature visibility via Spring Cloud Config:
```yaml
example-feature:
  enabled: true
  analytics-enabled: true
  saga-compensation-enabled: true
```

## API Endpoints

### Entity CRUD

| Method | Endpoint | Description | Authority |
|--------|----------|-------------|-----------|
| GET | `/api/v1/example-entities` | List entities (paginated) | VIEWER |
| GET | `/api/v1/example-entities/{id}` | Get by ID | VIEWER |
| POST | `/api/v1/example-entities` | Create entity | USER |
| PUT | `/api/v1/example-entities/{id}` | Update entity | MANAGER |
| DELETE | `/api/v1/example-entities/{id}` | Delete entity | ADMIN |

### Analytics

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/analytics/summary` | Aggregate statistics |
| GET | `/api/v1/analytics/trends` | Time-series data |

### Health & Monitoring

| Endpoint | Description |
|----------|-------------|
| `/actuator/health` | Service health |
| `/actuator/health/examplefeature` | Feature health |
| `/actuator/metrics` | Current metrics |
| `/actuator/prometheus` | Prometheus format |

## Event Streaming

### Topics

- `chinz.examplefeature.entity.created.v1`: Entity creation events
- `chinz.examplefeature.entity.updated.v1`: Entity update events
- `chinz.examplefeature.entity.deleted.v1`: Entity deletion events
- `chinz.examplefeature.entity.events.dlq.v1`: Dead-letter queue

### Event Structure

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "eventType": "ExampleEntityCreated",
  "timestamp": "2026-03-26T10:30:00.000Z",
  "traceId": "trace-id-for-distributed-tracing",
  "data": {
    "entityId": "507f1f77bcf86cd799439011",
    "name": "Entity Name",
    "status": "ACTIVE"
  }
}
```

## Known Limitations

1. **Single Document Transactions**: Multi-document transactions not optimized; use saga pattern for distributed operations
2. **Read Consistency**: Analytics projections eventual consistency (typically <5s lag)
3. **Soft Deletes**: Physical deletion not supported; use status=ARCHIVED
4. **Partition Scaling**: Current partition count (3) suitable for <10k events/sec
5. **Schema Validation**: DB-level validation minimal; rely on application validators

## Monitoring & Alerts

### Key Metrics to Monitor

1. **API Response Time**
   - p99 latency: < 500ms
   - p95 latency: < 200ms

2. **Kafka Consumer Lag**
   - Alert if lag > 1000 messages
   - Indicates slow event processing

3. **Database Connections**
   - Alert if pool utilization > 80%
   - Indicates connection leak

4. **Error Rates**
   - Alert if 4xx errors > 1%
   - Alert if 5xx errors > 0.1%

### Health Check

```bash
curl http://localhost:8080/actuator/health/examplefeature
```

Response:
```json
{
  "status": "UP",
  "components": {
    "mongodb": {"status": "UP"},
    "kafka": {"status": "UP"}
  }
}
```

## Support & Troubleshooting

See [runbook.md](runbook.md) for troubleshooting guide.
See [deployment.md](deployment.md) for deployment procedures.

## Contributing

1. Follow spec-driven development (TDD)
2. Maintain >80% code coverage
3. Use conventional commits
4. Create ADRs for architectural decisions

## References

- [ADR 001: Architecture](../adr/examplefeature-001-architecture.md)
- [Data Model](../data-model/examplefeature-model.md)
- [Event Schema](../events/examplefeature-events.md)
- [OpenAPI Spec](../../resources/openapi/examplefeature-v1.yaml)
