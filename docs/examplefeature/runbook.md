# Example Feature - Operations Runbook

## Common Issues & Resolutions

### 1. Service Won't Start

**Symptom**: `[main] c.e.c.ChinzApplication : Failed to start application`

**Causes & Resolutions**:

#### MongoDB Connection Failed
```
Error: MongoException: All servers offline
```
- **Check**: `telnet localhost 27017`
- **Fix**: Start MongoDB
  ```bash
  docker run -d -p 27017:27017 mongo:latest
  # Or for existing container
  docker start mongodb
  ```

#### Kafka Connection Failed
```
Error: KafkaException: Unable to find any brokers in bootstrap list
```
- **Check**: Kafka broker logs
- **Fix**: Start Kafka cluster
  ```bash
  # Standalone: follow Kafka quickstart
  # Docker: docker-compose up kafka
  ```

#### Port Already in Use
```
Error: Address already in use: 8080
```
- **Check**: `lsof -i :8080`
- **Fix**: Kill existing process or use different port:
  ```bash
  java -jar app.jar --server.port=8081
  ```

### 2. High Memory Usage

**Symptom**: Heap memory approaching limit, slow requests

**Diagnosis**:
```bash
# Check current heap
jmap -heap <pid> | grep Used

# Get heap histogram
jmap -histo <pid> | head -20
```

**Solutions**:
1. Increase heap size:
   ```bash
   java -Xmx2g -Xms1g -jar app.jar
   ```

2. Reduce connection pool:
   ```properties
   spring.data.mongodb.maxPoolSize=30  # Default: 100
   ```

3. Check for memory leaks in logs:
   ```bash
   grep -i "OutOfMemory" logs/*.log
   ```

### 3. Database Performance Degradation

**Symptom**: Slow queries, high database CPU

**Diagnosis**:
```bash
# MongoDB: Enable query profiling
db.setProfilingLevel(1, { slowms: 100 })

# Get slow queries
db.system.profile.find({ millis: { $gt: 100 } }).sort({ ts: -1 }).limit(10)
```

**Solutions**:
1. Create missing indexes:
   ```bash
   # From MongoIndexConfig initialization
   db.example_entities.createIndex({ "status": 1, "createdAt": -1 })
   ```

2. Analyze query plans:
   ```bash
   db.example_entities.find({status: "ACTIVE"}).explain("executionStats")
   ```

3. Remove unused indexes:
   ```bash
   db.example_entities.getIndexes()
   db.example_entities.dropIndex("indexName")
   ```

### 4. Kafka Message Loss

**Symptom**: Events not being consumed, consumer lag growing

**Diagnosis**:
```bash
# Check consumer group status
kafka-consumer-groups.sh --describe --group example-feature-group --bootstrap-server localhost:9092

# Check topic details
kafka-topics.sh --describe --topic chinz.examplefeature.entity.created.v1 --bootstrap-server localhost:9092
```

**Solutions**:
1. Reset consumer offset to beginning:
   ```bash
   kafka-consumer-groups.sh --reset-offsets --group example-feature-group \
     --to-earliest --execute --bootstrap-server localhost:9092
   ```

2. Check error logs:
   ```bash
   grep -i "deserialization\|ERROR.*event" logs/*.log
   ```

3. Monitor DLQ:
   ```bash
   # Start consumer on DLQ topic
   kafka-console-consumer.sh --topic chinz.examplefeature.entity.events.dlq.v1 \
     --from-beginning --bootstrap-server localhost:9092
   ```

### 5. JWT Token Issues

**Symptom**: `401 Unauthorized` on all requests

**Diagnosis**:
```bash
# Check token expiration
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/example-entities
# Response: 401 Unauthorized - invalid_token

# Decode token (on jwt.io for testing)
# Payload should have: iss, sub, iat, exp
```

**Solutions**:
1. Verify secret key:
   ```properties
   # app.properties
   app.security.jwt.secret=your-secret-key-must-be-256-bits-minimum
   ```

2. Check expiration setting:
   ```properties
   # Default 24 hours
   app.security.jwt.expiration=86400000
   ```

3. For testing, use test token endpoint:
   ```bash
   curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"test","password":"test"}'
   ```

### 6. Distributed Tracing Issues

**Symptom**: Trace IDs not appearing in logs

**Diagnosis**:
```bash
tail -f logs/examplefeature.log | grep "traceId"
```

**Solutions**:
1. Verify filter is registered:
   ```bash
   curl -v http://localhost:8080/api/v1/example-entities | grep "X-Trace-ID"
   ```

2. Check logback configuration:
   ```xml
   <!-- src/main/resources/logback-spring.xml -->
   <pattern>%mdc{traceId} %msg%n</pattern>
   ```

3. Ensure MDC pattern in logger:
   ```properties
   logging.pattern.console=%d{HH:mm:ss} [%thread] %mdc{traceId} %-5level %logger{36} - %msg%n
   ```

## Performance Tuning

### API Response Time Optimization

1. **Connection Pooling**:
   ```properties
   # MongoDB
   spring.data.mongodb.connection-string=mongodb://localhost:27017/chinz-db?maxPoolSize=50&minPoolSize=20

   # Kafka Producer batching
   spring.kafka.producer.batch-size=32768
   spring.kafka.producer.linger-ms=100
   ```

2. **Caching Strategy**:
   - Cache frequently accessed entities (list operations)
   - Implement cache invalidation on updates

3. **Database Query Optimization**:
   - Use covered queries (fields in index)
   - Avoid large documentscans
   - Use pagination limits

### Load Testing

```bash
# Using Apache JMeter or similar
# Expected: Handle 1000 req/sec with <200ms p95 latency

# Simple load test
while true; do 
  curl -s http://localhost:8080/api/v1/example-entities?page=0&size=10
done
```

## Monitoring Dashboards

### Prometheus Metrics Setup

Access metrics at: `http://localhost:8080/actuator/prometheus`

Key metrics:
- `examplefeature_entity_created_total`: Entities created
- `examplefeature_entity_updated_total`: Entities updated
- `examplefeature_entity_operation_time`: Operation latency
- `http_server_requests_seconds`: HTTP request timing

### Grafana Dashboard

Import dashboard JSON:
```json
{
  "dashboard": {
    "title": "Example Feature",
    "panels": [
      {
        "title": "Requests/sec",
        "targets": [{"expr": "rate(http_server_requests_seconds_count[1m])"}]
      },
      {
        "title": "Entity Created Rate",
        "targets": [{"expr": "rate(examplefeature_entity_created_total[1m])"}]
      },
      {
        "title": "Kafka Consumer Lag",
        "targets": [{"expr": "kafka_consumer_lag"}]
      }
    ]
  }
}
```

## Emergency Procedures

### Service Recovery

```bash
# 1. Check service status
systemctl status chinz

# 2. Collect diagnostics
mkdir -p /tmp/diagnostics
jstack $PID > /tmp/diagnostics/stacktrace.txt
jmap -dump:live,format=b,file=/tmp/diagnostics/heap.bin $PID

# 3. Gracefully shutdown
kill -SIGTERM $PID
# Wait 30 seconds for graceful shutdown

# 4. Force kill if needed
kill -SIGKILL $PID

# 5. Restart service
systemctl start chinz
```

### Data Recovery

```bash
# MongoDB backup
mongodump --uri "mongodb://localhost:27017/chinz-db" --out ./backup

# Restore
mongorestore --uri "mongodb://localhost:27017/chinz-db" ./backup

# Kafka topic recovery (replay from beginning)
kafka-consumer-groups.sh --reset-offsets --group example-feature-group \
  --to-earliest --execute --bootstrap-server localhost:9092
```

### Escalation Path

1. **Level 1**: Check logs, restart service
2. **Level 2**: Verify dependencies (MongoDB, Kafka)
3. **Level 3**: Contact DB team, check infrastructure
4. **Level 4**: File incident, involve architects
