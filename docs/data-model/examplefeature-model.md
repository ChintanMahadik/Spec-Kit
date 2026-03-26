# Data Model: Example Feature Entities

## ExampleEntity Domain Model

### Entity Definition
```java
@Document(collection = "example_entities")
public record ExampleEntity(
    String id,
    String externalId,
    String name,
    String description,
    String status, // ACTIVE, INACTIVE, ARCHIVED
    Map<String, Object> metadata,
    LocalDateTime createdAt,
    String createdBy,
    LocalDateTime updatedAt,
    String updatedBy,
    Long version // Optimistic locking
) {
    public ExampleEntity {
        requireNonNull(id);
        requireNonNull(name);
        requireNonNull(status);
    }
}
```

### MongoDB Schema
```json
{
  "_id": ObjectId,
  "externalId": "string",
  "name": "string (required)",
  "description": "string",
  "status": "enum: ACTIVE|INACTIVE|ARCHIVED",
  "metadata": {
    "type1": "value1",
    "type2": {
      "nested": "value"
    }
  },
  "createdAt": ISODate,
  "createdBy": "string",
  "updatedAt": ISODate,
  "updatedBy": "string",
  "version": NumberLong
}
```

### Indexes & Performance Considerations

#### Required Indexes
```javascript
db.example_entities.createIndex({ "externalId": 1 }, { unique: true })
db.example_entities.createIndex({ "status": 1, "createdAt": -1 })
db.example_entities.createIndex({ "createdAt": 1 }, { expireAfterSeconds: 2592000 })
db.example_entities.createIndex({ "name": "text" })
```

#### Index Explanation
- **externalId Index**: Fast lookup by external identifiers
- **Status + CreatedAt Index**: Enable list queries filtered by status with time ordering
- **TTL Index**: Auto-delete documents after 30 days if needed
- **Text Index**: Full-text search on name field

#### Performance Recommendations
- Use covered queries when possible by including needed fields in index
- Set batch size to 1000 for bulk operations
- Connect using connection pooling (min 10, max 50)
- Use read preference SECONDARY for analytics queries if replica set available

### Relationships
- **ExampleEntity** → **AnalyticsProjection** (one-to-many, event-driven)
- **ExampleEntity** → **Kafka Events** (produces domain events)

### Example JSON Documents

#### Minimal Document
```json
{
  "_id": ObjectId("507f1f77bcf86cd799439011"),
  "externalId": "EXT-001",
  "name": "Sample Entity",
  "status": "ACTIVE",
  "createdAt": ISODate("2026-03-26T10:00:00Z"),
  "createdBy": "system",
  "updatedAt": ISODate("2026-03-26T10:00:00Z"),
  "updatedBy": "system",
  "version": 1
}
```

#### Full Document
```json
{
  "_id": ObjectId("507f1f77bcf86cd799439012"),
  "externalId": "EXT-002",
  "name": "Complete Entity",
  "description": "This is a fully populated entity",
  "status": "ACTIVE",
  "metadata": {
    "priority": "HIGH",
    "owner": {
      "id": "user-123",
      "name": "John Doe",
      "email": "john@example.com"
    },
    "tags": ["important", "urgent"],
    "customFields": {
      "field1": "value1",
      "field2": 42
    }
  },
  "createdAt": ISODate("2026-03-25T14:30:00Z"),
  "createdBy": "user-123",
  "updatedAt": ISODate("2026-03-26T15:45:00Z"),
  "updatedBy": "user-456",
  "version": 5
}
```

### Validation Rules
- **name**: Required, non-empty, max 255 characters
- **externalId**: Must be unique across collection
- **status**: Must be one of: ACTIVE, INACTIVE, ARCHIVED
- **metadata**: Optional, but if provided must be valid JSON object
- **version**: Auto-managed by application for optimistic locking

### Concurrency Strategy
Use **Optimistic Locking** via version field:
- Read entity with current version
- Apply modifications
- Update only if version hasn't changed: `db.example_entities.updateOne({_id: id, version: oldVersion}, {$set: {...}, $inc: {version: 1}})`
- Retry on version mismatch

### Archival Strategy
- Soft delete: Set `status` to ARCHIVED instead of hard delete
- TTL Index removes archived documents after 30 days if needed
- Audit trail maintained via event log in Kafka
