# Tracking Service API Troubleshooting Guide

## Summary of Fixes Applied

### 1. Added Global Exception Handler
**File**: `tracking-service/src/main/java/com/swifteats/tracking/controller/GlobalExceptionHandler.java`

- Handles validation errors (`MethodArgumentNotValidException`)
- Handles illegal arguments (`IllegalArgumentException`)
- Handles general exceptions with proper error messages
- Returns structured error responses

### 2. Improved Parameter Binding
**File**: `tracking-service/src/main/java/com/swifteats/tracking/controller/TrackingController.java`

- Explicitly specified parameter names in `@RequestParam` annotations
- Added null checks for required parameters
- Better error responses for missing parameters

### 3. Added Input Validation
**File**: `tracking-service/src/main/java/com/swifteats/tracking/service/TrackingService.java`

- Validates driver ID, latitude, longitude before processing
- Validates coordinate ranges (-90 to 90 for latitude, -180 to 180 for longitude)
- Validates radius is positive
- Better error messages for invalid inputs

### 4. Added Compiler Parameters
**File**: `tracking-service/pom.xml`

- Added `<maven.compiler.parameters>true</maven.compiler.parameters>` to preserve parameter names in bytecode
- Fixes parameter binding issues similar to catalog-service

## API Endpoints

### 1. Update Driver Location
**POST** `/api/tracking/location`

**Request Body**:
```json
{
  "driverId": "driver-123",
  "latitude": 19.0760,
  "longitude": 72.8777,
  "orderId": "order-456"  // Optional
}
```

**Test**:
```bash
curl -X POST http://localhost:8083/api/tracking/location \
  -H "Content-Type: application/json" \
  -d '{
    "driverId": "driver-123",
    "latitude": 19.0760,
    "longitude": 72.8777,
    "orderId": "order-456"
  }'
```

**Expected Response**: `200 OK`

### 2. Get Driver Location
**GET** `/api/tracking/driver/{driverId}`

**Test**:
```bash
curl http://localhost:8083/api/tracking/driver/driver-123
```

**Expected Response**:
```json
{
  "driverId": "driver-123",
  "orderId": "order-456",
  "latitude": 19.0760,
  "longitude": 72.8777,
  "timestamp": "2024-01-18T01:50:00",
  "speed": null,
  "heading": null
}
```

### 3. Find Nearby Drivers
**GET** `/api/tracking/nearby?latitude=19.0760&longitude=72.8777&radiusKm=5.0`

**Test**:
```bash
curl "http://localhost:8083/api/tracking/nearby?latitude=19.0760&longitude=72.8777&radiusKm=5.0"
```

**Expected Response**:
```json
["driver-123", "driver-456", "driver-789"]
```

### 4. Get Distance to Location
**GET** `/api/tracking/distance?driverId=driver-123&latitude=19.0760&longitude=72.8777`

**Test**:
```bash
curl "http://localhost:8083/api/tracking/distance?driverId=driver-123&latitude=19.0760&longitude=72.8777"
```

**Expected Response**: `5.234` (distance in kilometers)

### 5. Get All Active Drivers
**GET** `/api/tracking/drivers`

**Test**:
```bash
curl http://localhost:8083/api/tracking/drivers
```

**Expected Response**:
```json
["driver-123", "driver-456", "driver-789"]
```

### 6. Remove Driver
**DELETE** `/api/tracking/driver/{driverId}`

**Test**:
```bash
curl -X DELETE http://localhost:8083/api/tracking/driver/driver-123
```

**Expected Response**: `200 OK`

## Common Issues and Solutions

### Issue 1: "400 Bad Request" - Validation Errors

**Symptom**: API returns 400 with validation error message

**Possible Causes**:
- Missing required fields (driverId, latitude, longitude)
- Invalid coordinate ranges
- Invalid data types

**Solution**:
1. Check request body/parameters match the expected format
2. Ensure latitude is between -90 and 90
3. Ensure longitude is between -180 and 180
4. Ensure driverId is not null or empty

**Example Error Response**:
```json
{
  "error": "Validation failed",
  "message": "Invalid request parameters",
  "fieldErrors": {
    "latitude": "Latitude must be between -90 and 90",
    "driverId": "Driver ID is required"
  }
}
```

### Issue 2: "404 Not Found" - Driver Not Found

**Symptom**: Get driver location returns 404

**Possible Causes**:
- Driver location was never updated
- Driver was removed
- Driver ID doesn't exist in Redis

**Solution**:
1. First update driver location using POST `/api/tracking/location`
2. Then query the driver location
3. Check Redis connection

**Test Flow**:
```bash
# Step 1: Update location
curl -X POST http://localhost:8083/api/tracking/location \
  -H "Content-Type: application/json" \
  -d '{"driverId": "driver-123", "latitude": 19.0760, "longitude": 72.8777}'

# Step 2: Get location
curl http://localhost:8083/api/tracking/driver/driver-123
```

### Issue 3: "500 Internal Server Error"

**Symptom**: API returns 500 error

**Possible Causes**:
- Redis connection issues
- Redis not running
- Network connectivity problems

**Solution**:
1. Check if Redis is running:
   ```bash
   docker ps | grep redis
   # or
   redis-cli ping
   ```
2. Check Redis connection in application.yml:
   ```yaml
   spring:
     data:
       redis:
         host: localhost
         port: 6379
   ```
3. Check tracking-service logs for detailed error messages

### Issue 4: Empty Results from Nearby Drivers

**Symptom**: `/api/tracking/nearby` returns empty array `[]`

**Possible Causes**:
- No drivers have been added to tracking
- No drivers within the specified radius
- Drivers are too far from the center point

**Solution**:
1. First add some driver locations:
   ```bash
   curl -X POST http://localhost:8083/api/tracking/location \
     -H "Content-Type: application/json" \
     -d '{"driverId": "driver-1", "latitude": 19.0760, "longitude": 72.8777}'
   
   curl -X POST http://localhost:8083/api/tracking/location \
     -H "Content-Type: application/json" \
     -d '{"driverId": "driver-2", "latitude": 19.0800, "longitude": 72.8800}'
   ```
2. Then search with a larger radius:
   ```bash
   curl "http://localhost:8083/api/tracking/nearby?latitude=19.0760&longitude=72.8777&radiusKm=10.0"
   ```

### Issue 5: Parameter Binding Errors

**Symptom**: Error like "Name for argument of type [java.lang.Double] not specified"

**Solution**: 
- Fixed by adding `maven.compiler.parameters=true` in pom.xml
- Explicitly specified parameter names in `@RequestParam`
- Rebuild the service:
  ```bash
  mvn clean compile -pl tracking-service
  ```

## Testing Checklist

### Prerequisites
- [ ] Redis is running (check with `docker ps` or `redis-cli ping`)
- [ ] Tracking service is running on port 8083
- [ ] Health check passes: `curl http://localhost:8083/actuator/health`

### Test Sequence

1. **Update Location**:
   ```bash
   curl -X POST http://localhost:8083/api/tracking/location \
     -H "Content-Type: application/json" \
     -d '{"driverId": "test-driver-1", "latitude": 19.0760, "longitude": 72.8777}'
   ```
   Expected: `200 OK`

2. **Get Location**:
   ```bash
   curl http://localhost:8083/api/tracking/driver/test-driver-1
   ```
   Expected: JSON with driver location

3. **Find Nearby**:
   ```bash
   curl "http://localhost:8083/api/tracking/nearby?latitude=19.0760&longitude=72.8777&radiusKm=5.0"
   ```
   Expected: Array with at least `["test-driver-1"]`

4. **Get Distance**:
   ```bash
   curl "http://localhost:8083/api/tracking/distance?driverId=test-driver-1&latitude=19.0800&longitude=72.8800"
   ```
   Expected: Distance in kilometers (e.g., `0.523`)

5. **Get All Drivers**:
   ```bash
   curl http://localhost:8083/api/tracking/drivers
   ```
   Expected: Array with driver IDs

6. **Remove Driver**:
   ```bash
   curl -X DELETE http://localhost:8083/api/tracking/driver/test-driver-1
   ```
   Expected: `200 OK`

## Redis Verification

### Check if Drivers are in Redis

```bash
# Connect to Redis
docker exec -it swifteats-redis redis-cli

# Check geospatial key
ZRANGE driver:location:all 0 -1 WITHSCORES

# Check driver order mapping
GET driver:order:test-driver-1
```

### Manual Redis Commands

```bash
# Add a driver location manually
GEOADD driver:location:all 72.8777 19.0760 test-driver-1

# Get driver location
GEOPOS driver:location:all test-driver-1

# Find nearby drivers
GEORADIUS driver:location:all 72.8777 19.0760 5 km
```

## Health Check

### Service Health
```bash
curl http://localhost:8083/actuator/health
```

**Expected Response**:
```json
{
  "status": "UP",
  "components": {
    "redis": {
      "status": "UP"
    }
  }
}
```

### Redis Connection Test
```bash
# From tracking-service logs, look for:
# "Started TrackingServiceApplication" - Service started
# "Connected to Redis" - Redis connection successful
```

## Performance Notes

- **High Throughput**: Designed for 2k events/sec peak
- **TTL**: Driver locations expire after 1 hour (3600 seconds)
- **Geospatial Operations**: Uses Redis GEO commands for efficient location queries
- **Batch Operations**: Consider batching location updates for better performance

## Next Steps

If APIs are still not working:

1. **Check Logs**: Review tracking-service application logs for detailed error messages
2. **Verify Redis**: Ensure Redis is accessible and responding
3. **Test Manually**: Use the curl commands above to test each endpoint individually
4. **Check Network**: Ensure services can communicate (localhost vs Docker network)
5. **Restart Services**: Try restarting both Redis and tracking-service

## Example Complete Test Flow

```bash
# 1. Health check
curl http://localhost:8083/actuator/health

# 2. Add driver location
curl -X POST http://localhost:8083/api/tracking/location \
  -H "Content-Type: application/json" \
  -d '{"driverId": "driver-001", "latitude": 19.0760, "longitude": 72.8777, "orderId": "order-001"}'

# 3. Get driver location
curl http://localhost:8083/api/tracking/driver/driver-001

# 4. Find nearby drivers (should include driver-001)
curl "http://localhost:8083/api/tracking/nearby?latitude=19.0760&longitude=72.8777&radiusKm=5.0"

# 5. Get distance to another location
curl "http://localhost:8083/api/tracking/distance?driverId=driver-001&latitude=19.0800&longitude=72.8800"

# 6. Get all active drivers
curl http://localhost:8083/api/tracking/drivers

# 7. Remove driver
curl -X DELETE http://localhost:8083/api/tracking/driver/driver-001
```
