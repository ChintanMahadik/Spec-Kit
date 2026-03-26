# Example Feature - Deployment Checklist

## Pre-Deployment Validation

### Code Quality Checks

- [ ] Code coverage > 80% across all modules
  ```bash
  ./gradlew test jacocoTestReport
  # Check build/reports/jacoco/test/html/index.html
  ```

- [ ] All tests passing
  ```bash
  ./gradlew clean test
  ```

- [ ] No high-severity security vulnerabilities
  ```bash
  ./gradlew dependencyCheckAnalyze
  # Check build/reports/dependency-check-report.html
  ```

- [ ] Sonar quality gate passing
  ```bash
  ./gradlew sonarqube -Dsonar.host.url=http://sonarqube:9000
  ```

### Infrastructure Validation

- [ ] MongoDB connectivity verified
  ```bash
  mongosh --eval "db.version()"
  ```

- [ ] Kafka cluster health verified
  ```bash
  kafka-broker-api-versions.sh --bootstrap-server localhost:9092
  ```

- [ ] Network connectivity to all services
  ```bash
  curl http://mongodb:27017  # Should timeout or connect
  nc -zv localhost 9092       # Kafka
  ```

### Configuration Validation

- [ ] All required environment variables set
  ```bash
  # Required:
  - SPRING_PROFILES_ACTIVE=examplefeature
  - APP_SECURITY_JWT_SECRET (256-bit minimum)
  - SPRING_DATA_MONGODB_URI
  - SPRING_KAFKA_BOOTSTRAP_SERVERS
  ```

- [ ] Database schema initialized
  ```bash
  # MongoDB indexes created by MongoIndexConfig
  db.example_entities.getIndexes()
  # Should have: _id, externalId, status_createdAt, text index
  ```

- [ ] Kafka topics created
  ```bash
  kafka-topics.sh --describe --bootstrap-server localhost:9092 | \
    grep "chinz.examplefeature"
  # Should show 3+ topics created
  ```

### Health Check Validation

- [ ] Service health endpoint responds
  ```bash
  curl http://localhost:8080/actuator/health
  # Should return {"status":"UP"}
  ```

- [ ] Feature health endpoint responds
  ```bash
  curl http://localhost:8080/actuator/health/examplefeature
  # Should show mongodb and kafka status
  ```

- [ ] Metrics endpoint accessible
  ```bash
  curl http://localhost:8080/actuator/prometheus | head -20
  # Should show metrics in Prometheus format
  ```

### Load & Performance Testing

- [ ] Service handles expected load
  ```bash
  # Test: 100 concurrent requests
  ab -n 1000 -c 100 http://localhost:8080/api/v1/example-entities

  # Expected:
  # - Requests per second: >500
  # - Response time (mean): <100ms
  # - Failed requests: 0
  ```

- [ ] Database query performance acceptable
  ```bash
  # MongoDB: Check slow query log
  db.system.profile.find().sort({ ts: -1 }).limit(5)
  # Should show queries < 100ms
  ```

- [ ] Kafka event processing timely (< 5s lag)
  ```bash
  kafka-consumer-groups.sh --describe --group example-feature-group \
    --bootstrap-server localhost:9092
  # Lag per partition should be < 10 messages
  ```

### Security Validation

- [ ] JWT token generation working
  ```bash
  curl -X POST http://localhost:8080/api/v1/auth/login \
    -H "Content-Type: application/json" \
    -d '{"username":"admin","password":"test"}'
  # Should return valid JWT token
  ```

- [ ] RBAC properly enforced
  ```bash
  # Unauthenticated request
  curl http://localhost:8080/api/v1/example-entities
  # Should return 401 Unauthorized

  # Insufficient role
  curl -H "Authorization: Bearer $VIEWER_TOKEN" \
    -X POST http://localhost:8080/api/v1/example-entities \
    -d '{...}'
  # Should return 403 Forbidden
  ```

- [ ] Input validation working
  ```bash
  # Invalid payload
  curl -X POST http://localhost:8080/api/v1/example-entities \
    -H "Authorization: Bearer $TOKEN" \
    -d '{}'
  # Should return 400 Bad Request
  ```

### Documentation Verification

- [ ] API documentation generated
  ```bash
  curl http://localhost:8080/v3/api-docs | jq '.paths' | head -20
  ```

- [ ] Swagger UI accessible
  ```bash
  Browser: http://localhost:8080/swagger-ui.html
  # Should render with all endpoints
  ```

- [ ] README.md is current
  - Architecture diagram present
  - Installation steps accurate
  - Configuration options documented

## Deployment Steps

### Pre-Deployment Notification

- [ ] Notify stakeholders of scheduled deployment
- [ ] Schedule deployment window (off-peak hours preferred)
- [ ] Prepare rollback procedure
- [ ] Alert monitoring team

### Blue-Green Deployment (Recommended)

1. **Deploy to Green Environment**
   ```bash
   # Blue (current production): port 8080
   # Green (new version): port 8081

   java -jar app.jar --server.port=8081 --spring.profiles.active=examplefeature
   ```

2. **Health Check Green**
   ```bash
   curl http://localhost:8081/actuator/health
   # Should be UP
   ```

3. **Run Integration Tests on Green**
   ```bash
   ./gradlew integrationTest -Dserver.port=8081
   ```

4. **Switch Load Balancer**
   ```bash
   # Update nginx/load balancer to route to 8081
   ```

5. **Monitor Blue Cutover**
   - Watch logs for errors
   - Monitor metrics dashboard
   - Check error rate < 0.1%

6. **Keep Blue as Fallback** (15 minutes)
   - If issues detected, switch back to Blue
   - Then investigate root cause

### Rolling Deployment (for multi-instance)

```bash
# Instance 1: Deploy and health check
./deploy.sh instance1
curl http://instance1:8080/actuator/health

# Instance 2: Deploy and health check
./deploy.sh instance2
curl http://instance2:8080/actuator/health

# Monitor for 5 minutes, then complete instance 3+
```

## Post-Deployment Validation

### Immediate Checks (First 5 minutes)

- [ ] Application is running
  ```bash
  curl http://localhost:8080/actuator/info
  ```

- [ ] No increase in error rate
  ```bash
  # Check logs for errors
  tail -f logs/examplefeature.log | grep ERROR
  ```

- [ ] Database connectivity working
  ```bash
  curl http://localhost:8080/actuator/health | jq '.components.mongodb'
  ```

- [ ] Kafka connection active
  ```bash
  curl http://localhost:8080/actuator/health | jq '.components.kafka'
  ```

### Short-term Monitoring (First hour)

- [ ] CPU usage normal (< 70%)
- [ ] Memory usage stable (< 80% heap)
- [ ] Request latency within SLA
  - p95: < 200ms
  - p99: < 500ms
- [ ] Error rate < 0.1%
- [ ] No database connection errors
- [ ] Kafka consumer lag manageable (< 10 messages)

### Regression Testing

```bash
# Run smoke tests
./gradlew smokeTest -Dserver.url=http://localhost:8080

# Execute key workflows
POST /api/v1/example-entities  # Create
GET /api/v1/example-entities   # List
PUT /api/v1/example-entities/_id  # Update
DELETE /api/v1/example-entities/_id  # Delete

# Verify events published
kafka-console-consumer.sh --topic chinz.examplefeature.entity.created.v1 \
  --from-beginning --max-messages 1 --bootstrap-server localhost:9092
```

## Rollback Procedure

### When to Rollback

- [ ] Error rate > 1%
- [ ] Service becomes unavailable (health check fails)
- [ ] Database corrupted (data integrity issues)
- [ ] Unexpected data loss
- [ ] Security vulnerability discovered

### Rollback Steps

1. **Immediate: Switch traffic back to Blue**
   ```bash
   # Load balancer: Route to 8080 (old version)
   ```

2. **Verify Rollback**
   ```bash
   curl http://localhost:8080/actuator/health
   # Should show UP status
   ```

3. **Monitor Old Version**
   - Check error rate returns to normal
   - Verify no cascading failures
   - Monitor for 15 minutes

4. **Investigate Failure** (post-incident)
   - Collect logs and metrics from failed deployment
   - Analyze root cause
   - Document findings
   - Update deployment procedures if needed

5. **Retry Deployment**
   - Fix identified issues
   - Repeat validation and deployment cycle
   - Consider phased rollout instead

### Rollback Safety Net

- [ ] Keep previous version deployed for 30 minutes
- [ ] Monitor database logs for replication issues
- [ ] Keep Kafka offset backups
- [ ] Document all manual interventions

## Post-Deployment Documentation

- [ ] Update deployment date/version in README
- [ ] Document any issues encountered
- [ ] Collect metrics baseline for new version
- [ ] Notify stakeholders of successful deployment
- [ ] Schedule post-deployment review (24 hours later)

## Integration Workflows (Manual Testing)

### Complete Workflow Test

```bash
# 1. Create entity
RESPONSE=$(curl -s -X POST http://localhost:8080/api/v1/example-entities \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test Entity",
    "description": "Post-deployment test",
    "externalId": "TEST-001"
  }')

ID=$(echo $RESPONSE | jq -r '.id')
echo "Created: $ID"

# 2. Get created entity
curl -s -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/v1/example-entities/$ID | jq .

# 3. Update entity
curl -s -X PUT http://localhost:8080/api/v1/example-entities/$ID \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Updated Test Entity",
    "status": "ACTIVE"
  }' | jq .

# 4. Delete entity
curl -s -X DELETE http://localhost:8080/api/v1/example-entities/$ID \
  -H "Authorization: Bearer $TOKEN"

echo "Workflow test completed successfully"
```

## Sign-Off

- [ ] Deployment performed by: _________________
- [ ] Date/Time: _________________
- [ ] Validated by: _________________
- [ ] All checks passed:  YES / NO
- [ ] Issues reported: _________________
- [ ] Rollback status: NOT REQUIRED / REQUIRED (action taken)
