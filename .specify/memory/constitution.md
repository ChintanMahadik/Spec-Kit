<!-- 
SYNC IMPACT REPORT
==================
Version Change: -- → 1.0.0 (Initial Ratification)
Modified Principles: N/A (new document)
Added Sections: 8 Core Principles, Technology Stack, Governance & Amendment Process
Removed Sections: None
Templates Updated: plan-template.md (Constitution Check section alignment verified)
Status: Initial ratification complete
-->

# Chinz Constitution

## Core Principles

### I. Microservice Independence (NON-NEGOTIABLE)

Each microservice MUST maintain complete autonomy in development, deployment, and operation. Services MUST NOT share databases, directly reference each other's internal data structures, or create compile-time dependencies. Every service owns its MongoDB instance with independent schemas. Clear bounded contexts MUST be established at architecture design time. Service boundaries are immutable once established—if a boundary violation is discovered, the services MUST be redesigned or merged.

**Rationale**: Microservice architecture delivers independent scalability, deployment, and fault isolation only when services are truly decoupled. Shared databases or internal dependencies reintroduce monolithic coupling and defeat the core benefits of the microservice model.

---

### II. Event-Driven Architecture (NON-NEGOTIABLE)

Inter-service communication MUST use asynchronous, event-based messages via Kafka topics. Synchronous point-to-point HTTP calls between services are PROHIBITED except for health checks and read-only data queries. Every state change (Create, Update, Delete) MUST emit a domain event to Kafka with a defined schema. Event producers MUST use event versioning to support multiple subscribers with different implementations. Topic naming MUST follow the pattern: `[service-name].[entity].[verb]` (e.g., `user-service.user.created`, `user-service.user.deleted`).

**Rationale**: Asynchronous events decouple services in time and implementation, enabling independent evolution, easier testing, and automatic audit trails of all state changes across the system.

---

### III. REST API Standards (MANDATORY FOR ALL SERVICES)

All REST endpoints MUST follow these standards:
- **Versioning**: API version in URL path (e.g., `/api/v1/users`)
- **Naming**: Resources as nouns, actions as HTTP verbs (GET, POST, PUT, DELETE, PATCH)
- **Status Codes**: 200 (success), 201 (created), 400 (bad request), 404 (not found), 409 (conflict), 500 (server error)
- **Error Response Format**: `{ "error": "message", "code": "ERROR_CODE", "timestamp": "ISO-8601" }`
- **Request/Response**: Invalid requests MUST be rejected with 400 and validation errors listed
- **Documentation**: Every endpoint MUST be documented in OpenAPI/Swagger format

Services MAY provide gRPC or message-based APIs in addition to REST, but REST MUST be the primary interface for cross-service queries.

**Rationale**: Consistency across microservices ensures predictable client behavior, reduces cognitive load, and enables generic tooling for monitoring and debugging.

---

### IV. Data Consistency (EVENTUAL CONSISTENCY MODEL)

The system operates under eventual consistency. Direct database queries across service boundaries are PROHIBITED. If a service needs data from another service:
- **For reads**: Use the other service's REST API (request-response)
- **For state changes**: Publish an event and subscribe to domain events from other services
- **Never**: Query another service's MongoDB directly or share database connections

ACID transactions are limited to a single service's database. Multi-service transactions MUST use the Saga pattern with compensating transactions. Distributed transaction orchestration MUST be event-driven (e.g., a User service publishes "user.created", and dependent services subscribe and react). Conflicts arising from eventual consistency MUST be documented in feature specs and handled with explicit conflict resolution logic.

**Rationale**: Distributed systems cannot guarantee strong consistency efficiently. Designing explicitly for eventual consistency from the start prevents data corruption and unpredictable latency.

---

### V. Logging & Monitoring (MANDATORY)

All services MUST implement:
- **Structured Logging**: JSON format with `timestamp`, `service`, `level`, `message`, `context` fields
- **Distributed Tracing**: Every request MUST carry a unique trace ID (X-Trace-ID header) propagated across services
- **Health Checks**: `/health` endpoint returning `{ "status": "UP"/"DOWN", "timestamp": "ISO-8601" }` and optional dependency health
- **Metrics**: Export Prometheus metrics: request latency, error rate, Kafka consumer lag, database connection pool status
- **Alerting**: Define alerting thresholds for error rates (>1%), latency (p99 > threshold), consumer lag (>1000 messages)

Logs MUST NOT contain sensitive data (passwords, PII). Use log aggregation (e.g., ELK Stack, Datadog) for centralized analysis.

**Rationale**: Distributed systems are opaque without structured observability. Consistent logging and tracing enable rapid diagnosis of issues across service boundaries.

---

### VI. Testing Discipline (NON-NEGOTIABLE)

Every service MUST maintain:
- **Unit Tests**: >80% code coverage, testing business logic in isolation (mocked dependencies)
- **Integration Tests**: Database interactions, message publishing/consuming, contract tests with other services
- **Contract Tests**: Verify REST API contracts and Kafka event schemas between services
- **End-to-End Tests**: Critical user journeys tested in a containerized test environment

Test execution MUST be automated in CI/CD. No merge without passing tests. Contract changes MUST NOT break existing subscribers (backward compatibility required).

**Rationale**: Microservices amplify the blast radius of bugs (one service affects many). Rigorous testing compensates by catching issues early and documenting service contracts.

---

### VII. Documentation (MANDATORY)

Every service and feature MUST include:
- **README**: Service purpose, how to run locally, build and deployment steps
- **API Documentation**: OpenAPI/Swagger spec, example requests/responses
- **Architecture Decisions**: ADRs (Architecture Decision Records) for non-obvious design choices
- **Data Models**: Entity diagrams and MongoDB schema documentation
- **Event Contracts**: Kafka topic schemas (Avro or JSON Schema) and sample payloads
- **Runbooks**: Troubleshooting guides for operational incidents

Documentation MUST be co-located with code and updated in the same PR that changes the code. Stale documentation blocks future changes.

**Rationale**: Microservices require clear contracts and operational knowledge. Without documentation, teams waste time reverse-engineering intent and reproducing bugs.

---

### VIII. Security (NON-NEGOTIABLE)

All services MUST implement:
- **Authentication**: JWT or OAuth2 tokens for service-to-service calls; user authentication via identity service
- **Authorization**: Role-based access control (RBAC) on all endpoints; users can only access their own data
- **Data Validation**: All inputs validated before processing; reject malformed JSON/payloads with 400 errors
- **Encrypted Communications**: TLS 1.2+ for all inter-service communication; plaintext communication prohibited
- **Secrets Management**: API keys, database credentials stored in secure vaults (NOT in code); never logged or exposed in errors
- **Dependency Management**: Regular security scanning for vulnerable dependencies; automated updates for patches

No service MUST grant permissions based on trust alone. Every request MUST be authenticated and authorized.

**Rationale**: Distributed systems have larger attack surface. Defense-in-depth (authentication, authorization, encryption, validation) is essential.

---

## Technology Stack Requirements

### Mandatory Versions

- **Java**: 22 (LTS recommended for production, 22 for feature parity)
- **Spring Boot**: 4.1.x or later
- **Spring Cloud**: Latest stable version compatible with Spring Boot 4.1
- **Spring Data MongoDB**: Latest stable version
- **Kafka Client**: Latest stable version (3.x+)
- **Build Tool**: Gradle 8.5+ with wrapper

### Required Dependencies by Service Type

**All Services**:
- Spring Boot Web (REST API framework)
- Spring Data MongoDB (database)
- Spring Kafka (Kafka client)
- Spring Actuator (health checks, metrics)
- Micrometer Prometheus (metrics export)
- Lombok (reduce boilerplate)
- Jackson (JSON serialization)
- JUnit 5 (testing)
- Mockito (mocking in tests)

**User Management Service** (specific):
- Spring Security (authentication/authorization)
- JWT or OAuth2 library (token handling)
- Validation library (Jakarta Bean Validation)

### Prohibited Technologies

- Shared database connections across services
- Direct service-to-service database queries
- Synchronous REST calls for state change notifications (Kafka only)
- Hardcoded credentials or environment-specific logic

---

## Development Workflow & Quality Gates

### Code Review Requirements

Every pull request MUST:
- Pass all automated tests (unit, integration, contract)
- Achieve >80% code coverage for new/modified code
- Include updated documentation and ADRs for architectural changes
- Verify no API contract breakage (backward compatibility)
- Be reviewed and approved by at least one other team member

### Deployment Process

1. Merge to main branch
2. Automated CI/CD pipeline builds and tests
3. Build Docker image, push to registry
4. Deploy to staging environment
5. Run smoke tests and contract tests
6. Manual approval for production deployment
7. Deploy to production with canary or blue-green strategy
8. Monitor error rates and latency for 24 hours

Breaking changes MUST include a deprecation period (minimum 2 service releases) before removal.

### Compliance Checks

All pull requests MUST verify alignment with this constitution:
- [ ] No shared database references
- [ ] State changes emit Kafka events
- [ ] REST endpoints follow /api/v[N]/ naming
- [ ] Logging includes structured JSON with service name and trace ID
- [ ] New external dependencies approved by team
- [ ] Security checklist: inputs validated, secrets not logged, TLS enforced

---

## Governance & Amendment Process

### Constitution Authority

This constitution is the single source of truth for Chinz architecture decisions. All code, PRs, and deployments MUST conform. When practices conflict with the constitution, the constitution takes precedence.

### Amendment Process

1. **Proposal**: Document the amendment in a GitHub issue or ADR with rationale
2. **Discussion**: Team consensus required; exceptions or extensions must be justified
3. **Approval**: Lead architect and at least 2 senior team members approve
4. **Version Bump**: Increment version (MAJOR for principle removals/redefinitions, MINOR for new principles, PATCH for clarifications)
5. **Communication**: Announce amendment to all team members; update dependent documentation
6. **Migration**: For breaking changes, provide migration guidance and timeline

### Review Cadence

Constitution MUST be reviewed quarterly to capture learnings from production experience. Amendments are ratified immediately upon approval; version history is maintained.

### Guidance Documents

Runtime development guidance is documented in `.specify/templates/plan-template.md` and individual feature specifications. These MUST remain aligned with this constitution's principles but MAY provide implementation-specific details.

---

**Version**: 1.0.0 | **Ratified**: 2026-03-26 | **Last Amended**: 2026-03-26
