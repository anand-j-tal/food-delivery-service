# SwiftEats Testing Guide

This guide provides comprehensive instructions for testing all microservices in the SwiftEats platform.

## Table of Contents

1. [Prerequisites](#prerequisites)
2. [Environment Setup](#environment-setup)
3. [Starting Services](#starting-services)
4. [Service Health Checks](#service-health-checks)
5. [API Testing](#api-testing)
6. [Integration Testing](#integration-testing)
7. [Simulation Testing](#simulation-testing)
8. [Performance Testing](#performance-testing)
9. [Troubleshooting](#troubleshooting)

## Prerequisites

- Java 17 or higher
- Maven 3.8+
- Docker and Docker Compose
- curl or Postman for API testing
- Access to terminal/command prompt

## Environment Setup

### Step 1: Start Infrastructure Services

Start all required infrastructure (PostgreSQL, MongoDB, Redis, RabbitMQ):

```bash
docker-compose up -d
```

Verify all containers are running:

```bash
docker-compose ps
```

Expected output should show all 4 services as "Up":
- swifteats-postgres
- swifteats-mongodb
- swifteats-redis
- swifteats-rabbitmq

### Step 2: Verify Infrastructure Health

**PostgreSQL:**
```bash
docker exec -it swifteats-postgres pg_isready -U swifteats
```

**MongoDB:**
```bash
docker exec -it swifteats-mongodb mongosh --eval "db.adminCommand('ping')" -u swifteats -p swifteats123 --authenticationDatabase admin
```

**Redis:**
```bash
docker exec -it swifteats-redis redis-cli ping
```
Expected: `PONG`

**RabbitMQ:**
```bash
docker exec -it swifteats-rabbitmq rabbitmq-diagnostics ping
```

### Step 3: Build All Services

```bash
mvn clean install -DskipTests
```

## Starting Services

Start each service in a separate terminal window:

### Terminal 1: Order Service
```bash
cd order-service
mvn spring-boot:run
```

Wait for: `Started OrderServiceApplication`

### Terminal 2: Catalog Service
```bash
cd catalog-service
mvn spring-boot:run
```

Wait for: `Started CatalogServiceApplication`

### Terminal 3: Tracking Service
```bash
cd tracking-service
mvn spring-boot:run
```

Wait for: `Started TrackingServiceApplication`

### Terminal 4: Simulation Utility (Optional)
```bash
cd simulation-utility
mvn spring-boot:run
```

This will automatically:
- Create 50 customers
- Create 50 drivers
- Create 50 orders
- Start GPS simulation

## Service Health Checks

### Order Service (Port 8081)

```bash
curl http://localhost:8081/actuator/health
```

Expected response:
```json
{
  "status": "UP",
  "components": {
    "db": {"status": "UP"},
    "rabbit": {"status": "UP"}
  }
}
```

### Catalog Service (Port 8082)

```bash
curl http://localhost:8082/actuator/health
```

Expected response:
```json
{
  "status": "UP",
  "components": {
    "mongo": {"status": "UP"},
    "redis": {"status": "UP"}
  }
}
```

### Tracking Service (Port 8083)

```bash
curl http://localhost:8083/actuator/health
```

Expected response:
```json
{
  "status": "UP",
  "components": {
    "redis": {"status": "UP"}
  }
}
```

## API Testing

### Order Service APIs

#### 1. Create an Order

```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "customer-001",
    "restaurantId": "rest-001",
    "items": [
      {
        "menuItemId": "item-001",
        "name": "Butter Chicken",
        "quantity": 2,
        "price": 100
      },
      {
        "menuItemId": "item-005",
        "name": "Naan",
        "quantity": 4,
        "price": 30
      }
    ],
    "totalAmount": 320,
    "deliveryAddress": "123 Main Street, Mumbai, Maharashtra 400001"
  }'
```

Expected response: Order object with generated ID and status `PENDING` or `CONFIRMED`

#### 2. Get Order by ID

```bash
curl http://localhost:8081/api/orders/{orderId}
```

Replace `{orderId}` with the ID from the create response.

#### 3. Get Orders by Customer

```bash
curl http://localhost:8081/api/orders/customer/customer-001
```

#### 4. Update Order Status

```bash
curl -X PUT "http://localhost:8081/api/orders/{orderId}/status?status=PREPARING"
```

Valid statuses: `PENDING`, `CONFIRMED`, `PREPARING`, `READY_FOR_PICKUP`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`

#### 5. Assign Driver to Order

```bash
curl -X PUT "http://localhost:8081/api/orders/{orderId}/assign-driver?driverId=driver-001"
```

### Catalog Service APIs

#### 1. Create Restaurant

```bash
curl -X POST http://localhost:8082/api/restaurants \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Maharashtra Spice",
    "description": "Authentic Maharashtrian cuisine",
    "cuisineType": "Maharashtrian",
    "address": "456 Food Street",
    "city": "Mumbai",
    "state": "Maharashtra",
    "pincode": "400001",
    "phone": "+91-9876543210",
    "email": "info@maharashtraspice.com",
    "rating": 4.5,
    "totalRatings": 150,
    "isActive": true,
    "menuItems": [
      {
        "id": "item-001",
        "name": "Vada Pav",
        "description": "Spicy potato fritter in a bun",
        "category": "Street Food",
        "price": 20,
        "isAvailable": true,
        "preparationTimeMinutes": 5
      },
      {
        "id": "item-002",
        "name": "Pav Bhaji",
        "description": "Spicy vegetable curry with bread",
        "category": "Main Course",
        "price": 70,
        "isAvailable": true,
        "preparationTimeMinutes": 15
      }
    ]
  }'
```

#### 2. Get Restaurant by ID

```bash
curl http://localhost:8082/api/restaurants/{restaurantId}
```

#### 3. Get Restaurants by City

```bash
curl http://localhost:8082/api/restaurants/city/Mumbai
```

#### 4. Get Restaurants by Cuisine

```bash
curl http://localhost:8082/api/restaurants/cuisine/Maharashtrian
```

#### 5. Search Restaurants

```bash
curl "http://localhost:8082/api/restaurants/search?name=Spice"
```

#### 6. Get Restaurant Menu

```bash
curl http://localhost:8082/api/restaurants/{restaurantId}/menu
```

#### 7. Get Menu Item

```bash
curl http://localhost:8082/api/restaurants/{restaurantId}/menu/{menuItemId}
```

### Tracking Service APIs

#### 1. Update Driver Location

```bash
curl -X POST http://localhost:8083/api/tracking/location \
  -H "Content-Type: application/json" \
  -d '{
    "driverId": "driver-001",
    "latitude": 19.0760,
    "longitude": 72.8777,
    "orderId": "order-001"
  }'
```

#### 2. Get Driver Location

```bash
curl http://localhost:8083/api/tracking/driver/driver-001
```

Expected response:
```json
{
  "driverId": "driver-001",
  "orderId": "order-001",
  "latitude": 19.0760,
  "longitude": 72.8777,
  "timestamp": "2024-01-17T18:00:00"
}
```

#### 3. Find Nearby Drivers

```bash
curl "http://localhost:8083/api/tracking/nearby?latitude=19.0760&longitude=72.8777&radiusKm=5.0"
```

#### 4. Get Distance to Location

```bash
curl "http://localhost:8083/api/tracking/distance?driverId=driver-001&latitude=19.0760&longitude=72.8777"
```

#### 5. Get All Active Drivers

```bash
curl http://localhost:8083/api/tracking/drivers
```

#### 6. Remove Driver from Tracking

```bash
curl -X DELETE http://localhost:8083/api/tracking/driver/driver-001
```

## Integration Testing

### Test Scenario 1: Complete Order Flow

1. **Create a restaurant** (Catalog Service)
2. **Create an order** (Order Service)
3. **Verify order status** (Order Service)
4. **Update driver location** (Tracking Service)
5. **Assign driver to order** (Order Service)
6. **Track order delivery** (Tracking Service)

### Test Scenario 2: Event-Driven Communication

1. **Create an order** (Order Service)
2. **Check RabbitMQ Management UI** at http://localhost:15672
   - Login: `swifteats` / `swifteats123`
   - Navigate to Queues
   - Verify `order.created.queue` has messages
3. **Check outbox events** in PostgreSQL:
   ```sql
   SELECT * FROM outbox_events WHERE status = 'PENDING';
   ```

### Test Scenario 3: Caching Verification

1. **Get restaurants by city** (Catalog Service) - First call hits MongoDB
2. **Get restaurants by city again** (Catalog Service) - Second call hits Redis cache
3. **Check response times** - Cached response should be <200ms

## Simulation Testing

### Enable Simulation

The simulation utility runs automatically if `simulation.enabled=true` in `simulation-utility/src/main/resources/application.yml`.

### Verify Simulation Data

#### Check Customers in PostgreSQL

```bash
docker exec -it swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT COUNT(*) FROM customers;"
```

Expected: 50 customers

#### Check Orders in PostgreSQL

```bash
docker exec -it swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT COUNT(*) FROM orders;"
```

Expected: 50 orders

#### Check Drivers in Redis

```bash
docker exec -it swifteats-redis redis-cli ZCARD "driver:location:all"
```

Expected: 50 drivers

#### Verify GPS Updates

Monitor tracking service logs for continuous location updates every 5 seconds.

## Performance Testing

### Catalog Service Latency Test

Test P99 latency target (<200ms):

```bash
# First call (cache miss - may be slower)
time curl -s http://localhost:8082/api/restaurants/city/Mumbai > /dev/null

# Subsequent calls (cache hit - should be <200ms)
for i in {1..10}; do
  time curl -s http://localhost:8082/api/restaurants/city/Mumbai > /dev/null
done
```

### Tracking Service Throughput Test

Test GPS update throughput (2k events/sec target):

```bash
# Send 100 location updates rapidly
for i in {1..100}; do
  curl -X POST http://localhost:8083/api/tracking/location \
    -H "Content-Type: application/json" \
    -d "{\"driverId\":\"driver-$i\",\"latitude\":19.0760,\"longitude\":72.8777}" &
done
wait
```

### Order Service Transactional Outbox Test

1. **Create multiple orders** rapidly
2. **Check outbox events** are created
3. **Wait 5 seconds** (polling interval)
4. **Verify events are published** to RabbitMQ

## Monitoring and Verification

### RabbitMQ Management UI

Access: http://localhost:15672
- Username: `swifteats`
- Password: `swifteats123`

Check:
- **Queues**: Verify `order.created.queue` and `order.status.updated.queue` exist
- **Messages**: Check message counts and rates
- **Exchanges**: Verify `order.exchange` and `payment.exchange` exist

### Database Verification

#### PostgreSQL (Order Service)

```bash
docker exec -it swifteats-postgres psql -U swifteats -d swifteats_orders
```

Useful queries:
```sql
-- Check orders
SELECT id, customer_id, status, total_amount, created_at FROM orders LIMIT 10;

-- Check outbox events
SELECT id, event_type, status, created_at FROM outbox_events ORDER BY created_at DESC LIMIT 10;

-- Check customers
SELECT id, name, email FROM customers LIMIT 10;
```

#### MongoDB (Catalog Service)

```bash
docker exec -it swifteats-mongodb mongosh -u swifteats -p swifteats123 --authenticationDatabase admin
```

Useful commands:
```javascript
use swifteats_catalog
db.restaurants.find().limit(5)
db.restaurants.countDocuments()
```

#### Redis (Tracking & Cache)

```bash
docker exec -it swifteats-redis redis-cli
```

Useful commands:
```redis
# Check driver locations
ZCARD driver:location:all

# Get all driver IDs
ZRANGE driver:location:all 0 -1

# Check cache keys
KEYS *

# Get cache statistics
INFO stats
```

## Troubleshooting

### Service Won't Start

**Issue**: Port already in use
```bash
# Check what's using the port
netstat -ano | findstr :8081  # Windows
lsof -i :8081                 # Linux/Mac

# Kill the process or change port in application.yml
```

**Issue**: Database connection failed
- Verify Docker containers are running: `docker-compose ps`
- Check database credentials match in `application.yml`
- Verify network connectivity: `telnet localhost 5432`

### RabbitMQ Connection Issues

**Issue**: Connection refused
- Check RabbitMQ is running: `docker ps | grep rabbitmq`
- Verify credentials in `application.yml`
- Check RabbitMQ logs: `docker logs swifteats-rabbitmq`

### Redis Connection Issues

**Issue**: Connection timeout
- Verify Redis is running: `docker ps | grep redis`
- Test connection: `docker exec -it swifteats-redis redis-cli ping`
- Check Redis logs: `docker logs swifteats-redis`

### MongoDB Authentication Issues

**Issue**: Authentication failed
- Verify MongoDB credentials
- Check authSource is set to `admin` in connection string
- Test connection: `docker exec -it swifteats-mongodb mongosh -u swifteats -p swifteats123 --authenticationDatabase admin`

### Outbox Events Not Publishing

**Issue**: Events stuck in PENDING status
- Check `OutboxEventPublisher` is running (scheduled task)
- Verify RabbitMQ connection
- Check application logs for errors
- Manually trigger: Check if `@Scheduled` annotation is working

### Cache Not Working

**Issue**: Cache misses on every request
- Verify Redis connection
- Check `@Cacheable` annotations are present
- Verify `CacheConfig` is loaded
- Check cache keys: `docker exec -it swifteats-redis redis-cli KEYS "*cache*"`

### Simulation Not Running

**Issue**: No data created
- Check `simulation.enabled=true` in `application.yml`
- Verify all services are running before starting simulation
- Check simulation logs for errors
- Verify database connections

## Test Data Cleanup

### Reset PostgreSQL

```bash
docker exec -it swifteats-postgres psql -U swifteats -d swifteats_orders -c "TRUNCATE TABLE orders, order_items, outbox_events, customers CASCADE;"
```

### Reset MongoDB

```bash
docker exec -it swifteats-mongodb mongosh -u swifteats -p swifteats123 --authenticationDatabase admin --eval "use swifteats_catalog; db.restaurants.deleteMany({})"
```

### Reset Redis

```bash
docker exec -it swifteats-redis redis-cli FLUSHALL
```

### Reset RabbitMQ

Access Management UI and purge queues manually, or:
```bash
docker exec -it swifteats-rabbitmq rabbitmqctl purge_queue order.created.queue
docker exec -it swifteats-rabbitmq rabbitmqctl purge_queue order.status.updated.queue
```

## Automated Testing Scripts

### Health Check Script

Create `test-health.sh`:
```bash
#!/bin/bash
services=("order-service:8081" "catalog-service:8082" "tracking-service:8083")
for service in "${services[@]}"; do
  IFS=':' read -r name port <<< "$service"
  echo "Checking $name..."
  response=$(curl -s http://localhost:$port/actuator/health)
  if [[ $response == *"UP"* ]]; then
    echo "✅ $name is UP"
  else
    echo "❌ $name is DOWN"
  fi
done
```

### End-to-End Test Script

Create `test-e2e.sh`:
```bash
#!/bin/bash
# Create restaurant
REST_ID=$(curl -s -X POST http://localhost:8082/api/restaurants \
  -H "Content-Type: application/json" \
  -d '{"name":"Test Restaurant","city":"Mumbai","isActive":true}' | jq -r '.id')

# Create order
ORDER_ID=$(curl -s -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d "{\"customerId\":\"test-customer\",\"restaurantId\":\"$REST_ID\",\"items\":[{\"menuItemId\":\"item-1\",\"name\":\"Test Item\",\"quantity\":1,\"price\":100}],\"totalAmount\":100,\"deliveryAddress\":\"Test Address\"}" | jq -r '.id')

# Update location
curl -s -X POST http://localhost:8083/api/tracking/location \
  -H "Content-Type: application/json" \
  -d "{\"driverId\":\"test-driver\",\"latitude\":19.0760,\"longitude\":72.8777}"

echo "✅ E2E test completed. Order ID: $ORDER_ID"
```

## Best Practices

1. **Always start infrastructure first** before services
2. **Wait for health checks** before running tests
3. **Use unique IDs** for test data to avoid conflicts
4. **Clean up test data** after testing
5. **Monitor logs** during testing for errors
6. **Verify event publishing** in RabbitMQ Management UI
7. **Check database state** after operations
8. **Test error scenarios** (invalid data, missing resources)

## Next Steps

- Add unit tests for each service
- Implement integration tests with TestContainers
- Set up CI/CD pipeline with automated testing
- Add performance benchmarking
- Implement contract testing between services
