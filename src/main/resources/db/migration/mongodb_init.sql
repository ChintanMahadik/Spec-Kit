-- Database migration scripts for Example Feature
-- These scripts initialize the MongoDB database with required indexes and collections

-- Note: MongoDB uses JavaScript for migrations, not SQL
-- Script Example (would be in JavaScript or using Spring Data MongoDB):
/*
db.createCollection("example_entities", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["name", "status", "createdAt"],
      properties: {
        _id: { bsonType: "objectId" },
        externalId: { bsonType: "string" },
        name: { 
          bsonType: "string",
          description: "Entity name",
          minLength: 1,
          maxLength: 255
        },
        description: { bsonType: "string" },
        status: {
          enum: ["ACTIVE", "INACTIVE", "ARCHIVED"],
          description: "Current entity status"
        },
        metadata: { bsonType: "object" },
        createdAt: { bsonType: "date" },
        createdBy: { bsonType: "string" },
        updatedAt: { bsonType: "date" },
        updatedBy: { bsonType: "string" },
        version: { bsonType: "long" }
      }
    }
  }
});

-- Create indexes
db.example_entities.createIndex({ "externalId": 1 }, { unique: true });
db.example_entities.createIndex({ "status": 1, "createdAt": -1 });
db.example_entities.createIndex({ "name": "text" });
db.example_entities.createIndex(
  { "createdAt": 1 },
  { expireAfterSeconds: 2592000 }
);
*/

-- For Java-based migrations, use Spring Data MongoDB @Configuration classes
-- See MongoConfig.java and MongoIndexConfig.java for index creation

-- Collections to create:
-- 1. example_entities - Main domain entity collection
-- 2. analytics_projections - Read model for analytics queries
-- 3. event_store (optional) - Event sourcing if needed

-- Backup strategy:
-- Run daily: mongodump --uri "mongodb://..." --out /backup/$(date +%Y%m%d)
