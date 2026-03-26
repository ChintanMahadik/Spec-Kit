# ADR 001: Example Feature Architecture

## Status
Accepted

## Context
The Example Feature requires a scalable, event-driven architecture supporting CRUD operations with eventual consistency guarantees and comprehensive observability.

## Decision
Implement using following architectural patterns:

### Service Boundaries & Bounded Context
- **ExampleFeature Microservice**: Autonomous service responsible for managing example domain entities
- **Bounded Context**: All operations on example entities isolated within this service
- **API Version**: v1 REST endpoints under `/api/v1/example-entities`
- **Cross-service Communication**: Event-driven via Kafka for loose coupling

### Database Strategy - MongoDB
- **Primary Store**: MongoDB for flexible document schema
- **Collection**: `example_entities` collection with validated JSON schema
- **Index Strategy**:
  - Primary key index on `_id` (automatic)
  - Unique index on `externalId` if applicable
  - Compound index on frequently queried fields
  - TTL index on `createdAt` for data lifecycle management if needed
- **Transaction Support**: Single document ACID transactions by default; multi-document transactions for related operations

### Kafka Topic Naming Conventions
- **Topic Pattern**: `{domain}.{service}.{entity}.{event-type}.v{version}`
- **Example Topics**:
  - `chinz.examplefeature.entity.created.v1`
  - `chinz.examplefeature.entity.updated.v1`
  - `chinz.examplefeature.entity.deleted.v1`
- **Partitioning**: Partition by entity `id` for ordering guarantees per entity
- **Retention**: 7 days default; 30 days for audit events
- **Replication Factor**: 3 for production; 1 for development

### Event Schema Versioning Approach
- **Semantic Versioning**: v{major}.{minor}.{patch}
- **Backward Compatibility**: Consumers must handle schema changes gracefully
- **Header Schema Versioning**: Include `schema-version` header in all Kafka messages
- **Evolution Strategy**: Add new optional fields; never remove or rename existing fields
- **Schema Registry**: Future schema registry integration for strict validation

## Consequences
- **Benefits**:
  - Event-driven enables loose coupling between services
  - MongoDB provides schema flexibility for iterative development
  - Clear naming conventions improve observability
  - Versioning prevents breaking changes
  
- **Trade-offs**:
  - Initial complexity with Kafka and MongoDB setup
  - Eventual consistency requires sophisticated error handling
  - Requires asynchronous testing strategies

## Implementation Timeline
- Phase 1: Establish infrastructure and naming conventions
- Phase 2: Implement security and observability
- Phase 3: Build core REST API with event publishing
- Phase 4-5: Extend with advanced async features

## References
- Kafka Topic Naming Best Practices: https://www.confluent.io/blog/
- MongoDB Schema Design: https://docs.mongodb.com/
- Event-Driven Architecture Patterns: https://martinfowler.com/articles/
