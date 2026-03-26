# Event Schema: Example Feature Kafka Events

## Kafka Topic Definitions

### Core Topics
| Topic | Purpose | Partition Key | Retention | Consumers |
|-------|---------|---------------|-----------|-----------|
| `chinz.examplefeature.entity.created.v1` | Entity creation events | entity_id | 7 days | AnalyticsProjection, Logging |
| `chinz.examplefeature.entity.updated.v1` | Entity update events | entity_id | 7 days | AnalyticsProjection, Logging |
| `chinz.examplefeature.entity.deleted.v1` | Entity deletion events | entity_id | 7 days | AnalyticsProjection, Logging |
| `chinz.examplefeature.entity.events.dlq.v1` | Dead Letter Queue | entity_id | 30 days | Manual review |

## Event Structure (JSON Schema)

### Base Event Envelope (All Events)
```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "eventType": "ExampleEntityCreated|ExampleEntityUpdated|ExampleEntityDeleted",
  "eventVersion": "1.0.0",
  "schemaVersion": "1",
  "timestamp": "2026-03-26T10:30:00.000Z",
  "traceId": "x-trace-id-value",
  "correlationId": "correlation-id-value",
  "causationId": "event-id-that-caused-this"
}
```

### ExampleEntityCreated Event
**Topic**: `chinz.examplefeature.entity.created.v1`
**Partition Key**: `entity_id`

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "eventType": "ExampleEntityCreated",
  "eventVersion": "1.0.0",
  "schemaVersion": "1",
  "timestamp": "2026-03-26T10:30:00.000Z",
  "traceId": "trace-abc123",
  "correlationId": "corr-xyz789",
  "causationId": null,
  "data": {
    "entityId": "507f1f77bcf86cd799439011",
    "externalId": "EXT-001",
    "name": "Sample Entity",
    "description": "Entity description",
    "status": "ACTIVE",
    "metadata": {
      "priority": "HIGH",
      "owner": "user-123"
    },
    "createdBy": "user-456",
    "createdAt": "2026-03-26T10:30:00.000Z"
  }
}
```

### ExampleEntityUpdated Event
**Topic**: `chinz.examplefeature.entity.updated.v1`
**Partition Key**: `entity_id`

```json
{
  "eventId": "660f8400-e29b-41d4-a716-446655440001",
  "eventType": "ExampleEntityUpdated",
  "eventVersion": "1.0.0",
  "schemaVersion": "1",
  "timestamp": "2026-03-26T11:45:00.000Z",
  "traceId": "trace-def456",
  "correlationId": "corr-xyz789",
  "causationId": "550e8400-e29b-41d4-a716-446655440002",
  "data": {
    "entityId": "507f1f77bcf86cd799439011",
    "previousVersion": 1,
    "newVersion": 2,
    "changes": {
      "name": {
        "oldValue": "Sample Entity",
        "newValue": "Updated Sample Entity"
      },
      "status": {
        "oldValue": "ACTIVE",
        "newValue": "ACTIVE"
      },
      "metadata": {
        "oldValue": { "priority": "HIGH" },
        "newValue": { "priority": "CRITICAL", "reviewed": true }
      }
    },
    "updatedBy": "user-123",
    "updatedAt": "2026-03-26T11:45:00.000Z"
  }
}
```

### ExampleEntityDeleted Event
**Topic**: `chinz.examplefeature.entity.deleted.v1`
**Partition Key**: `entity_id`

```json
{
  "eventId": "770f8400-e29b-41d4-a716-446655440002",
  "eventType": "ExampleEntityDeleted",
  "eventVersion": "1.0.0",
  "schemaVersion": "1",
  "timestamp": "2026-03-26T12:30:00.000Z",
  "traceId": "trace-ghi789",
  "correlationId": "corr-xyz789",
  "causationId": "550e8400-e29b-41d4-a716-446655440003",
  "data": {
    "entityId": "507f1f77bcf86cd799439011",
    "externalId": "EXT-001",
    "reason": "MANUAL_DELETION|RETENTION_POLICY|CASCADE_DELETE",
    "deletedBy": "user-789",
    "deletedAt": "2026-03-26T12:30:00.000Z",
    "snapshot": {
      "name": "Sample Entity",
      "status": "ARCHIVED",
      "version": 5
    }
  }
}
```

## Event Versioning Strategy

### Version Format
- **Schema Version**: `{major}.{minor}.{patch}` in event header
- **Event Type Version**: Semantic versioning in eventVersion field
- **Current Version**: 1.0.0

### Evolution Rules
1. **Adding Fields**: 
   - Add to event schema as optional
   - Consumers must handle missing fields gracefully
   - No version bump for optional additions (patch bump only)

2. **Removing Fields**:
   - Never remove fields; mark as deprecated instead
   - Increment major version when truly removing
   - Provide alternative field immediately

3. **Renaming Fields**:
   - Not allowed; deprecate old field, introduce new field
   - Publish both for transition period
   - Increment major version

4. **Type Changes**:
   - Major version bump required
   - Provide dual-typed transition field
   - Support coexistence period

### Backwards Compatibility Example
```json
{
  "schemaVersion": "2",
  "data": {
    "entityId": "507f1f77bcf86cd799439011",
    "owner": "user-123",           // OLD: Deprecated
    "ownerId": "user-123",          // NEW: Replacement (v2)
    "ownerInfo": {                  // NEW: Extended info (v2)
      "id": "user-123",
      "name": "John Doe",
      "email": "john@example.com"
    }
  }
}
```

## Dead Letter Queue (DLQ) Handling

### Topic
`chinz.examplefeature.entity.events.dlq.v1`

### Trigger Scenarios
- Deserialization errors (invalid JSON schema)
- Consumer application errors after 3 retries
- Poison pill events

### DLQ Event Structure
```json
{
  "originalTopic": "chinz.examplefeature.entity.created.v1",
  "originalOffset": 12345,
  "originalPartition": 0,
  "originalMessage": {...},
  "errorType": "DESERIALIZATION_ERROR|PROCESSING_ERROR|POISON_PILL",
  "errorMessage": "Description of what went wrong",
  "errorStackTrace": "...",
  "retryCount": 3,
  "timestamp": "2026-03-26T15:00:00.000Z",
  "handledBy": "manual-review-team"
}
```

### Recovery Process
1. Manual investigation by ops team
2. Fix root cause in either producer or consumer
3. Replay event from DLQ if message is valid
4. Update event schema version if necessary

## Kafka Producer Configuration

### Producer Settings
```properties
acks=all                           # Wait for all replicas
retries=3                          # Retry failed sends
max.in.flight.requests.per.connection=5
compression.type=snappy            # Reduce network load
batch.size=32768                   # Batch messages
linger.ms=100                      # Wait for batching
```

### Idempotence
- Enable: `enable.idempotence=true`
- Automatically sets `acks=all`, `retries=MAX_INT`, `max.in.flight.requests=5`
- Ensures exactly-once semantics per partition

## Kafka Consumer Configuration

### Consumer Settings
```properties
fetch.min.bytes=1024
fetch.max.wait.ms=500
max.poll.records=500
session.timeout.ms=30000
auto.offset.reset=earliest         # Process from beginning on new group
enable.auto.commit=false            # Manual offset management
isolation.level=read_committed      # Consumer isolation
```

### Exactly-Once Semantics
- Manual offset commit only after successful processing
- Transaction support for coordinated commits across systems

## Monitoring & Alerting

### Key Metrics
- **Consumer Lag**: Alert if > 1000 messages
- **DLQ Rate**: Alert if > 10 messages/hour
- **Message Publishing Latency**: Alert if p99 > 500ms
- **Schema Validation Failures**: Alert if > 0

### Log Markers
- Use `[EVENT_PUBLISH]` marker for all outgoing events
- Use `[EVENT_CONSUME]` marker for all consumed events
- Include `eventId` and `traceId` in all log messages for tracing
