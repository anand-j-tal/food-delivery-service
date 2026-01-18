# Fix PostgreSQL Authentication Error

## Problem
```
FATAL: password authentication failed for user "swifteats"
```

This occurs when the PostgreSQL container was previously created with different credentials or the volume has old data.

## Solution: Reset PostgreSQL Container

### Step 1: Stop and Remove PostgreSQL Container

```bash
docker-compose down postgres
```

Or if you want to stop all services:

```bash
docker-compose down
```

### Step 2: Remove PostgreSQL Volume

**⚠️ WARNING: This will delete all data in PostgreSQL!**

```bash
docker volume rm food-delivery-service_postgres_data
```

Or if the volume has a different name, list all volumes first:

```bash
docker volume ls
```

Then remove the postgres volume (usually named `food-delivery-service_postgres_data` or `swifteats_postgres_data`).

### Step 3: Recreate PostgreSQL Container

```bash
docker-compose up -d postgres
```

### Step 4: Verify PostgreSQL is Running

```bash
docker-compose ps postgres
```

### Step 5: Test Connection

```bash
docker exec -it swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT version();"
```

If this works, the authentication is fixed!

## Alternative: Quick Reset (All Services)

If you want to reset everything:

```bash
# Stop all services
docker-compose down

# Remove all volumes (⚠️ This deletes ALL data)
docker volume rm food-delivery-service_postgres_data
docker volume rm food-delivery-service_mongodb_data
docker volume rm food-delivery-service_redis_data
docker volume rm food-delivery-service_rabbitmq_data

# Or remove all volumes at once
docker volume prune

# Start all services fresh
docker-compose up -d
```

## Verify Credentials Match

After recreating, verify the credentials:

### Check Docker Compose Configuration

```bash
docker exec -it swifteats-postgres env | grep POSTGRES
```

Should show:
```
POSTGRES_DB=swifteats_orders
POSTGRES_USER=swifteats
POSTGRES_PASSWORD=swifteats123
```

### Test Connection with psql

```bash
docker exec -it swifteats-postgres psql -U swifteats -d swifteats_orders
```

If it connects without asking for a password, credentials are correct.

## If Problem Persists

### Option 1: Manually Reset Password

```bash
# Connect as postgres superuser
docker exec -it swifteats-postgres psql -U postgres

# In psql, run:
ALTER USER swifteats WITH PASSWORD 'swifteats123';
\q
```

### Option 2: Check for Existing PostgreSQL on Host

If you have PostgreSQL running directly on your machine (not in Docker), it might be using port 5432:

```bash
# Windows
netstat -ano | findstr :5432

# Linux/Mac
lsof -i :5432
```

If something else is using port 5432, either:
- Stop the local PostgreSQL service
- Or change the port in docker-compose.yml

### Option 3: Use Different Port

Edit `docker-compose.yml`:

```yaml
postgres:
  ports:
    - "5433:5432"  # Changed from 5432:5432
```

Then update `application.yml` files:

```yaml
datasource:
  url: jdbc:postgresql://localhost:5433/swifteats_orders
```

## Prevention

To avoid this issue in the future:

1. **Always use docker-compose** to manage containers
2. **Don't manually create PostgreSQL containers** with different credentials
3. **Use environment variables** consistently
4. **Document any credential changes** in the team

## Quick Verification Script

Create `verify-postgres.sh`:

```bash
#!/bin/bash
echo "Testing PostgreSQL connection..."
docker exec -it swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT 'Connection successful!' as status;"
if [ $? -eq 0 ]; then
    echo "✅ PostgreSQL authentication is working!"
else
    echo "❌ Authentication failed. Follow FIX_POSTGRES_AUTH.md"
fi
```
