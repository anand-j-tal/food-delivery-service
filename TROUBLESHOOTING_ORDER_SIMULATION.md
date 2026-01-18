# Troubleshooting Order Simulation

## Issue: Orders Not Being Created

If orders are not being created by the simulation utility, follow these steps:

## Diagnostic Steps

### Step 1: Verify Order Service is Running

```bash
curl http://localhost:8081/actuator/health
```

Should return: `{"status":"UP"}`

If not running:
```bash
cd order-service
mvn spring-boot:run
```

### Step 2: Check Simulation Utility Logs

Look for these log messages:

**Expected logs:**
```
Starting order simulation...
Order service URL: http://localhost:8081
Found X customers in database
Creating order for customer: ...
Successfully created order for customer: ...
Order simulation completed! Created: X, Failed: Y
```

**Error indicators:**
- `Order service is not available` - Order service not running
- `Cannot connect to order-service` - Connection refused
- `HTTP error creating order` - Validation or server error
- `No customers found` - Bootstrap didn't run

### Step 3: Verify Customers Exist

```bash
docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT COUNT(*) FROM customers;"
```

Should show 50 customers.

If 0 customers:
- Check `simulation.enabled=true` in application.yml
- Check BootstrapService logs for errors
- Verify PostgreSQL connection

### Step 4: Check Order Service Logs

Look for:
- Order creation requests received
- Validation errors
- Database errors
- RabbitMQ connection issues

### Step 5: Test Order Creation Manually

```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "test-customer-id",
    "restaurantId": "rest-001",
    "items": [
      {
        "menuItemId": "item-001",
        "name": "Test Item",
        "quantity": 1,
        "price": 100
      }
    ],
    "totalAmount": 100,
    "deliveryAddress": "Test Address, Mumbai"
  }'
```

If this fails, the issue is with order-service, not simulation.

## Common Issues and Solutions

### Issue 1: Order Service Not Running

**Symptoms:**
- Log: `Order service is not available`
- Log: `Cannot connect to order-service`

**Solution:**
1. Start order-service:
   ```bash
   cd order-service
   mvn spring-boot:run
   ```
2. Wait for: `Started OrderServiceApplication`
3. Verify health: `curl http://localhost:8081/actuator/health`
4. Restart simulation-utility

### Issue 2: No Customers Found

**Symptoms:**
- Log: `No customers found. Please run bootstrap first.`
- Database query returns 0 customers

**Solution:**
1. Verify `simulation.enabled=true` in application.yml
2. Check BootstrapService ran successfully
3. Verify PostgreSQL connection
4. Check for errors in BootstrapService logs
5. Manually verify customers:
   ```bash
   docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT id, name FROM customers LIMIT 5;"
   ```

### Issue 3: Validation Errors

**Symptoms:**
- Log: `HTTP error creating order: Status=400`
- Order service returns 400 Bad Request

**Solution:**
1. Check order service logs for validation errors
2. Verify OrderDTO structure matches API expectations
3. Check that all required fields are present:
   - customerId (must exist in database)
   - restaurantId
   - items (non-empty)
   - totalAmount
   - deliveryAddress

### Issue 4: Customer ID Not Found

**Symptoms:**
- Log: `HTTP error creating order: Status=404` or `500`
- Order service can't find customer

**Solution:**
1. Verify customer IDs exist:
   ```bash
   docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT id FROM customers LIMIT 10;"
   ```
2. Check if customer IDs are being generated correctly
3. Verify JPA is generating UUIDs properly

### Issue 5: Timing Issues

**Symptoms:**
- Orders fail initially but work later
- Connection timeouts

**Solution:**
The updated code now:
- Checks order-service health before starting
- Waits 3 seconds for service to be ready
- Has proper timeouts configured

If still failing:
1. Increase wait time in OrderSimulator.run()
2. Start order-service first, wait 10 seconds, then start simulation-utility

### Issue 6: Database Connection Issues

**Symptoms:**
- BootstrapService fails
- No customers created
- PostgreSQL connection errors

**Solution:**
1. Verify PostgreSQL is running: `docker-compose ps postgres`
2. Check port is correct (5433 in application.yml)
3. Verify credentials match
4. Test connection:
   ```bash
   docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT 1;"
   ```

## Improved Error Handling

The updated OrderSimulator now:

1. **Checks order-service availability** before starting
2. **Better error logging** with specific error types:
   - Connection errors (service not running)
   - HTTP 4xx errors (validation/client errors)
   - HTTP 5xx errors (server errors)
3. **Returns success/failure status** for each order
4. **Tracks statistics**: Created vs Failed counts
5. **Proper timeouts** to avoid hanging

## Verification Commands

### Check Orders Created

```bash
docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT COUNT(*) FROM orders;"
```

### Check Recent Orders

```bash
docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT id, customer_id, status, total_amount, created_at FROM orders ORDER BY created_at DESC LIMIT 10;"
```

### Check Outbox Events

```bash
docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -c "SELECT COUNT(*) FROM outbox_events WHERE event_type = 'OrderCreated';"
```

### Check Order Service Health

```bash
curl http://localhost:8081/actuator/health
```

## Testing Order Creation Manually

If simulation fails, test manually:

```bash
# Get a customer ID first
CUSTOMER_ID=$(docker exec swifteats-postgres psql -U swifteats -d swifteats_orders -t -c "SELECT id FROM customers LIMIT 1;" | xargs)

# Create an order
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d "{
    \"customerId\": \"$CUSTOMER_ID\",
    \"restaurantId\": \"rest-001\",
    \"items\": [
      {
        \"menuItemId\": \"item-001\",
        \"name\": \"Butter Chicken\",
        \"quantity\": 2,
        \"price\": 100
      }
    ],
    \"totalAmount\": 200,
    \"deliveryAddress\": \"123 Test St, Mumbai\"
  }"
```

## Expected Behavior

When simulation runs successfully, you should see:

1. **BootstrapService logs:**
   ```
   Creating 50 customers...
   Created 50 customers successfully
   Creating 50 drivers...
   Created 50 drivers successfully
   ```

2. **OrderSimulator logs:**
   ```
   Starting order simulation...
   Order service URL: http://localhost:8081
   Found 50 customers in database
   Creating order for customer: <uuid>
   Successfully created order for customer: <uuid>
   ...
   Order simulation completed! Created: 50, Failed: 0
   ```

3. **Database verification:**
   - 50 customers in `customers` table
   - 50 orders in `orders` table
   - 50+ order items in `order_items` table
   - Outbox events in `outbox_events` table

## Next Steps

If orders still aren't being created:

1. **Check all logs** (simulation-utility and order-service)
2. **Verify order-service is healthy** before starting simulation
3. **Test manual order creation** to isolate the issue
4. **Check database** for any created orders
5. **Review error messages** in logs for specific issues
