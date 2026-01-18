# Fix PostgreSQL EOFException Connection Issue

## Problem

Getting `EOFException` when trying to connect to PostgreSQL Docker container, even though the container is running.

## Root Cause

The PostgreSQL port mapping in `docker-compose.yml` was incorrect:

**Before (WRONG):**
```yaml
ports:
  - "5433:5433"
```

This tries to map host port 5433 to container port 5433, but **PostgreSQL runs on port 5432 inside the container by default**.

**After (CORRECT):**
```yaml
ports:
  - "5433:5432"  # Map host port 5433 to container port 5432
```

This correctly maps host port 5433 to container port 5432 where PostgreSQL actually listens.

## Why This Causes EOFException

When the port mapping is wrong:
1. PostgreSQL listens on port **5432** inside the container
2. Docker tries to forward host port 5433 → container port 5433
3. Nothing is listening on container port 5433
4. Connection attempts fail with `EOFException` or `Connection refused`

## Solution

### Step 1: Fix docker-compose.yml

Update the port mapping from `"5433:5433"` to `"5433:5432"`:

```yaml
postgres:
  ports:
    - "5433:5432"  # host:container
```

### Step 2: Restart PostgreSQL Container

```bash
# Stop the container
docker-compose stop postgres

# Start it again with the corrected mapping
docker-compose up -d postgres

# Wait for it to be healthy
docker-compose ps postgres
```

### Step 3: Verify Connection

Test the connection:

```bash
# Test from host (using psql if installed)
psql -h localhost -p 5433 -U swifteats -d swifteats_orders

# Or test from inside the container
docker exec -it swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT version();"
```

## Application Configuration (Already Correct)

Your `application.yml` files are already correctly configured:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/swifteats_orders
    username: swifteats
    password: swifteats123
```

The application connects to `localhost:5433` (host port), which Docker forwards to container port 5432.

## Understanding Docker Port Mapping

The format is: `"HOST_PORT:CONTAINER_PORT"`

- **HOST_PORT**: Port on your host machine (5433 in this case)
- **CONTAINER_PORT**: Port inside the container (5432 for PostgreSQL)

```
Client (Application) → localhost:5433 (Host) → Docker → 5432 (Container) → PostgreSQL
```

## Verification Steps

1. **Check Container Status**:
   ```bash
   docker-compose ps postgres
   ```
   Should show "Up" and "healthy"

2. **Check Port Mapping**:
   ```bash
   docker port swifteats-postgres
   ```
   Should show: `5432/tcp -> 0.0.0.0:5433`

3. **Check PostgreSQL Logs**:
   ```bash
   docker logs swifteats-postgres | tail -20
   ```
   Should show "database system is ready to accept connections"

4. **Test Connection**:
   ```bash
   docker exec swifteats-postgres pg_isready -U swifteats
   ```
   Should show: `swifteats-postgres:5432 - accepting connections`

5. **Test from Application**:
   Start your service and check logs for successful database connection

## Common Errors and Fixes

### Error: "Connection refused"
- **Cause**: Port mapping incorrect or PostgreSQL not ready
- **Fix**: Correct port mapping, wait for health check

### Error: "EOFException"
- **Cause**: Wrong port mapping (container port doesn't match PostgreSQL)
- **Fix**: Use `"5433:5432"` mapping

### Error: "password authentication failed"
- **Cause**: Credentials don't match
- **Fix**: Verify credentials in docker-compose.yml and application.yml

### Error: "database does not exist"
- **Cause**: Database name mismatch
- **Fix**: Verify `POSTGRES_DB` in docker-compose.yml matches database name in connection URL

## Complete Reset (If Needed)

If issues persist after fixing the port mapping:

```bash
# Stop PostgreSQL
docker-compose stop postgres

# Remove the volume (⚠️ deletes all data)
docker volume rm food-delivery-service_postgres_data

# Restart with correct mapping
docker-compose up -d postgres

# Wait for health check
sleep 10
docker-compose ps postgres
```

## Prevention

Always remember:
- PostgreSQL **default port inside container**: 5432
- Docker port mapping format: `"HOST:CONTAINER"`
- Application connects to **HOST port** (5433)
- Docker forwards to **CONTAINER port** (5432)

## Summary

**The fix**: Change `"5433:5433"` to `"5433:5432"` in docker-compose.yml

**Why it works**: This correctly maps your host port 5433 to PostgreSQL's actual port 5432 inside the container.

After applying this fix, restart the PostgreSQL container and the EOFException should be resolved.
