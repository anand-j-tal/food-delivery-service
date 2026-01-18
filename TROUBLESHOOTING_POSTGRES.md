# Troubleshooting PostgreSQL Authentication

## Issue: "FATAL: password authentication failed for user 'swifteats'"

### Quick Fix Steps

#### Step 1: Verify PostgreSQL Container is Running

```bash
docker-compose ps postgres
```

Should show status as "Up" and "healthy".

#### Step 2: Test Connection from Container

```bash
docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT 'OK' as status;"
```

If this works, credentials are correct in the container.

#### Step 3: Check Environment Variables

```bash
docker exec swifteats-postgres env | grep POSTGRES
```

Should show:
```
POSTGRES_DB=swifteats_orders
POSTGRES_USER=swifteats
POSTGRES_PASSWORD=swifteats123
```

#### Step 4: Verify Application Configuration

Check that `application.yml` has correct credentials:
- Username: `swifteats`
- Password: `swifteats123`
- Database: `swifteats_orders`
- Port: `5432`

### Common Causes and Solutions

#### Cause 1: Container Started Before PostgreSQL Was Ready

**Solution**: Wait for PostgreSQL to be healthy before starting services:

```bash
# Wait for PostgreSQL to be ready
docker-compose up -d postgres
# Wait 10-15 seconds
docker-compose ps postgres  # Should show "healthy"

# Then start your services
```

#### Cause 2: Old Volume with Different Credentials

**Solution**: Reset PostgreSQL volume:

```bash
# Stop PostgreSQL
docker-compose stop postgres

# Remove volume (⚠️ Deletes all data)
docker volume rm food-delivery-service_postgres_data

# Start fresh
docker-compose up -d postgres
```

#### Cause 3: Connection Pool Exhausted

**Solution**: The application.yml now includes HikariCP connection pool settings with proper timeouts.

#### Cause 4: Port Conflict

**Solution**: Check if another PostgreSQL is using port 5432:

```bash
# Windows
netstat -ano | findstr :5432

# Linux/Mac
lsof -i :5432
```

If something else is using the port, stop it or change the port in docker-compose.yml.

#### Cause 5: Application Started Too Early

**Solution**: Add a startup delay or use Spring Boot's retry mechanism. The updated application.yml includes connection pool settings that help with this.

### Verification Commands

#### Test from Host Machine

```bash
# Using psql (if installed)
psql -h localhost -p 5432 -U swifteats -d swifteats_orders

# Or using Docker
docker exec swifteats-postgres psql -U swifteats -d swifteats_orders
```

#### Check PostgreSQL Logs

```bash
docker logs swifteats-postgres
```

Look for authentication errors or connection issues.

#### Check Application Logs

Look for connection errors in your service logs:
- `order-service`: Check startup logs
- `simulation-utility`: Check startup logs

### Complete Reset (Nuclear Option)

If nothing works, reset everything:

```bash
# Stop all services
docker-compose down

# Remove all volumes
docker volume rm food-delivery-service_postgres_data
docker volume rm food-delivery-service_mongodb_data
docker volume rm food-delivery-service_redis_data
docker volume rm food-delivery-service_rabbitmq_data

# Start fresh
docker-compose up -d

# Wait for all services to be healthy
docker-compose ps

# Then start your application services
```

### Prevention

1. **Always wait for PostgreSQL to be healthy** before starting application services
2. **Use docker-compose healthchecks** (already configured)
3. **Check logs** if connection fails
4. **Verify credentials** match between docker-compose.yml and application.yml

### Updated Configuration

The application.yml files now include:
- Connection timeout: 30 seconds
- Connection pool settings
- Connection test query

This helps with:
- Handling slow startup
- Connection retries
- Better error messages
