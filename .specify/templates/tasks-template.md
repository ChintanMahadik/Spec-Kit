---

description: "Task list template for feature implementation"
---

# Tasks: [FEATURE NAME]

**Input**: Design documents from `/specs/[###-feature-name]/`
**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: The examples below include test tasks. Tests are OPTIONAL - only include them if explicitly requested in the feature specification.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

- **Single project**: `src/`, `tests/` at repository root
- **Web app**: `backend/src/`, `frontend/src/`
- **Mobile**: `api/src/`, `ios/src/` or `android/src/`
- Paths shown below assume single project - adjust based on plan.md structure

<!-- 
  ============================================================================
  IMPORTANT: The tasks below are SAMPLE TASKS for illustration purposes only.
  
  The /speckit.tasks command MUST replace these with actual tasks based on:
  - User stories from spec.md (with their priorities P1, P2, P3...)
  - Feature requirements from plan.md
  - Entities from data-model.md
  - Endpoints from contracts/
  
  Tasks MUST be organized by user story so each story can be:
  - Implemented independently
  - Tested independently
  - Delivered as an MVP increment
  
  DO NOT keep these sample tasks in the generated tasks.md file.
  ============================================================================
-->

## Phase 1: Setup & Constitution Alignment (Shared Infrastructure)

**Purpose**: Project initialization, microservice structure, and Chinz Constitution v1.0.0 alignment

Chinz-specific setup tasks:

- [ ] T001 Create Spring Boot service scaffold with Spring Web, Spring Data MongoDB, Spring Kafka, Spring Actuator dependencies
- [ ] T002 [P] Initialize build.gradle with Java 22, Spring Boot 4.1, Spring Cloud, and mandatory test dependencies (JUnit 5, Mockito)
- [ ] T003 [P] Configure MongoDB connection and connection pooling for service instance
- [ ] T004 [P] Setup Kafka producer/consumer with Spring Kafka client
- [ ] T005 [P] Setup structured logging (SLF4J + JSON layout, trace ID propagation via MDC)
- [ ] T006 [P] Implement `/health` actuator endpoint (Spring Boot Actuator)
- [ ] T007 [P] Configure Prometheus metrics export (Micrometer)
- [ ] T008 Create OpenAPI/Swagger configuration for REST endpoints
- [ ] T009 Setup CI/CD pipeline to run tests, build, and publish Docker image

**Constitution Gate**: Verify database boundaries (no cross-service DB access), logging structure, Kafka topic naming, API versioning scheme

---

## Phase 2: Security & Observability (Blocking Prerequisites)

**Purpose**: Security controls and observability infrastructure MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No feature work can begin until this phase is complete

Chinz-specific foundational tasks:

- [ ] T010 Implement authentication (Spring Security with JWT/OAuth2) - all protected endpoints require valid token
- [ ] T011 [P] Implement authorization framework (RBAC - users can only access own data)
- [ ] T012 [P] Setup secrets management (environment variables or external vault for DB credentials, API keys)
- [ ] T013 [P] Configure input validation (Jakarta Bean Validation annotations on all DTOs)
- [ ] T014 [P] Implement error response handler returning standard format: `{ "error": "message", "code": "CODE", "timestamp": "ISO-8601" }`
- [ ] T015 Setup distributed tracing (X-Trace-ID header propagation across services)
- [ ] T016 [P] Create base entity classes with common fields (createdAt, updatedAt, version for optimistic locking)
- [ ] T017 [P] Setup base controller class with common error handling

**Checkpoint**: Foundation ready - feature implementation can now begin. Verify no secrets in code, all endpoints authenticated/authorized, logging structured.

---

## Phase 3: User Story 1 - [Title] (Priority: P1) 🎯 MVP

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 1 (REQUIRED per Constitution) ⚠️

> **NOTE: Write these tests FIRST, ensure they FAIL before implementation**

- [ ] T018 [P] [US1] Unit tests for [Entity] model in src/test/java/service/[ServiceTests].java (>80% coverage)
- [ ] T019 [P] [US1] Unit tests for [Service] business logic in src/test/java/service/[ServiceTests].java (mocked repository)
- [ ] T020 [US1] Integration test for MongoDB [Entity] persistence in src/test/java/integration/[EntityIT].java
- [ ] T021 [US1] Contract test for [endpoint] in src/test/java/contract/[ContractTest].java (OpenAPI verification)
- [ ] T022 [US1] Integration test for Kafka event publishing in src/test/java/integration/[KafkaIT].java

### Implementation for User Story 1

- [ ] T023 [P] [US1] Create [Entity] MongoDB model in src/main/java/model/[Entity].java
- [ ] T024 [P] [US1] Create [Entity]Repository Spring Data MongoDB repository interface
- [ ] T025 [US1] Implement [Service] business logic in src/main/java/service/[Service].java (depends on T023, T024)
- [ ] T026 [P] [US1] Implement REST controller with `/api/v1/[endpoint]` in src/main/java/controller/[Controller].java
- [ ] T027 [US1] Add input validation using Jakarta Bean Validation annotations
- [ ] T028 [US1] Implement event publishing to Kafka topic `[service].[entity].[verb]` (Principle II)
- [ ] T029 [US1] Add logging with structured JSON and trace ID propagation
- [ ] T030 [US1] Update OpenAPI/Swagger documentation with new endpoints and event schema

### Documentation & Quality Gates for User Story 1

- [ ] T031 [US1] Create Architecture Decision Record (ADR) for [design decision] in specs/[feature]/adr/
- [ ] T032 [US1] Document data model and MongoDB schema in specs/[feature]/data-model.md
- [ ] T033 [US1] Document Kafka event contracts (Avro/JSON Schema) for `[service].[entity].[verb]`
- [ ] T034 [US1] Verify code passes lint, security scans, and >80% test coverage
- [ ] T035 [US1] Verify no API contract breakage (backward compatible or deprecation planned)
- [ ] T036 [US1] Verify no hardcoded secrets, no PII in logs, inputs validated per Constitution (Principle VIII - Security)

**Checkpoint**: At this point, User Story 1 should be fully functional, tested (unit/integration/contract), documented, and deployed to staging. Verify Constitution compliance before production deployment.

---

## Phase 4: User Story 2 - [Title] (Priority: P2)

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 2 (OPTIONAL - only if tests requested) ⚠️

- [ ] T018 [P] [US2] Contract test for [endpoint] in tests/contract/test_[name].py
- [ ] T019 [P] [US2] Integration test for [user journey] in tests/integration/test_[name].py

### Implementation for User Story 2

- [ ] T020 [P] [US2] Create [Entity] model in src/models/[entity].py
- [ ] T021 [US2] Implement [Service] in src/services/[service].py
- [ ] T022 [US2] Implement [endpoint/feature] in src/[location]/[file].py
- [ ] T023 [US2] Integrate with User Story 1 components (if needed)

**Checkpoint**: At this point, User Stories 1 AND 2 should both work independently

---

## Phase 5: User Story 3 - [Title] (Priority: P3)

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 3 (OPTIONAL - only if tests requested) ⚠️

- [ ] T024 [P] [US3] Contract test for [endpoint] in tests/contract/test_[name].py
- [ ] T025 [P] [US3] Integration test for [user journey] in tests/integration/test_[name].py

### Implementation for User Story 3

- [ ] T026 [P] [US3] Create [Entity] model in src/models/[entity].py
- [ ] T027 [US3] Implement [Service] in src/services/[service].py
- [ ] T028 [US3] Implement [endpoint/feature] in src/[location]/[file].py

**Checkpoint**: All user stories should now be independently functional

---

[Add more user story phases as needed, following the same pattern]

---

## Phase N: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

- [ ] TXXX [P] Documentation updates in docs/
- [ ] TXXX Code cleanup and refactoring
- [ ] TXXX Performance optimization across all stories
- [ ] TXXX [P] Additional unit tests (if requested) in tests/unit/
- [ ] TXXX Security hardening
- [ ] TXXX Run quickstart.md validation

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational phase completion
  - User stories can then proceed in parallel (if staffed)
  - Or sequentially in priority order (P1 → P2 → P3)
- **Polish (Final Phase)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P2)**: Can start after Foundational (Phase 2) - May integrate with US1 but should be independently testable
- **User Story 3 (P3)**: Can start after Foundational (Phase 2) - May integrate with US1/US2 but should be independently testable

### Within Each User Story

- Tests (if included) MUST be written and FAIL before implementation
- Models before services
- Services before endpoints
- Core implementation before integration
- Story complete before moving to next priority

### Parallel Opportunities

- All Setup tasks marked [P] can run in parallel
- All Foundational tasks marked [P] can run in parallel (within Phase 2)
- Once Foundational phase completes, all user stories can start in parallel (if team capacity allows)
- All tests for a user story marked [P] can run in parallel
- Models within a story marked [P] can run in parallel
- Different user stories can be worked on in parallel by different team members

---

## Parallel Example: User Story 1

```bash
# Launch all tests for User Story 1 together (if tests requested):
Task: "Contract test for [endpoint] in tests/contract/test_[name].py"
Task: "Integration test for [user journey] in tests/integration/test_[name].py"

# Launch all models for User Story 1 together:
Task: "Create [Entity1] model in src/models/[entity1].py"
Task: "Create [Entity2] model in src/models/[entity2].py"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Test User Story 1 independently
5. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Deploy/Demo (MVP!)
3. Add User Story 2 → Test independently → Deploy/Demo
4. Add User Story 3 → Test independently → Deploy/Demo
5. Each story adds value without breaking previous stories

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - Developer A: User Story 1
   - Developer B: User Story 2
   - Developer C: User Story 3
3. Stories complete and integrate independently

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Verify tests fail before implementing
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Avoid: vague tasks, same file conflicts, cross-story dependencies that break independence
