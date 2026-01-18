# Restaurant Bootstrap Update

## Summary

The simulation utility has been updated to bootstrap **50 restaurants** with menu items in the catalog-service's MongoDB database. Additionally, the order simulator now automatically fetches and uses these restaurants when creating orders.

## Changes Made

### 1. BootstrapService Updates

**File**: `simulation-utility/src/main/java/com/swifteats/simulation/service/BootstrapService.java`

- Added `bootstrapRestaurants()` method that creates 50 restaurants with:
  - Random restaurant names (using Faker)
  - Various cuisine types (Maharashtrian, North Indian, South Indian, Chinese, Italian, etc.)
  - Cities across Maharashtra (Mumbai, Pune, Nagpur, etc.)
  - 5-15 menu items per restaurant with:
    - Random food names
    - Prices between ₹50-₹450
    - Categories (Main Course, Appetizer, Dessert, etc.)
    - Preparation times (10-45 minutes)
  - Ratings (3.0-5.0)
  - Contact information (phone, email, address)

- Restaurants are created via REST API call to catalog-service
- Progress logging every 10 restaurants
- Error handling with success/failure counts

### 2. OrderSimulator Updates

**File**: `simulation-utility/src/main/java/com/swifteats/simulation/service/OrderSimulator.java`

- Removed hardcoded restaurant IDs
- Added `fetchRestaurants()` method that:
  - Queries catalog-service for restaurants across multiple cities
  - Collects all restaurant IDs
  - Uses these IDs when creating orders
- Falls back to sample IDs if catalog-service is unavailable

### 3. Configuration Updates

**File**: `simulation-utility/src/main/resources/application.yml`

- Added `simulation.bootstrap.restaurants: 50` configuration
- Added `services.catalog-service: http://localhost:8082` URL

### 4. Dependency Updates

**File**: `simulation-utility/pom.xml`

- Added dependency on `catalog-service` to access `Restaurant` and `MenuItem` entities

## How It Works

### Bootstrap Flow

1. **BootstrapService** runs first (`@Order(1)` or default):
   - Creates 50 customers in PostgreSQL
   - Creates 50 drivers in Redis
   - **NEW**: Creates 50 restaurants in MongoDB via catalog-service API

2. **OrderSimulator** runs second (`@Order(2)`):
   - Fetches restaurant IDs from catalog-service
   - Creates 50 orders using fetched restaurant IDs
   - Orders reference actual restaurants created in step 1

3. **GPSSimulator** runs third:
   - Sends GPS updates for drivers

### Restaurant Creation Details

Each restaurant includes:
- **Name**: Random company name + "Restaurant"
- **Cuisine Type**: Random from 12 types
- **Location**: Random city in Maharashtra
- **Menu Items**: 5-15 items per restaurant
- **Rating**: 3.0-5.0 stars
- **Contact**: Phone, email, address

### Order Creation with Real Restaurants

- Orders now reference actual restaurant IDs from the database
- If catalog-service is unavailable, falls back to sample IDs
- Logs show which restaurants are being used

## Testing

### Prerequisites

1. Start all infrastructure:
   ```bash
   docker-compose up -d
   ```

2. Start all services:
   - `order-service` (port 8081)
   - `catalog-service` (port 8082)
   - `tracking-service` (port 8083)

3. Start simulation utility:
   ```bash
   cd simulation-utility
   mvn spring-boot:run
   ```

### Expected Output

```
Starting bootstrap data creation...
Creating 50 customers...
Created 50 customers successfully
Creating 50 drivers...
Created 50 drivers successfully
Creating 50 restaurants...
Created 10 restaurants so far...
Created 20 restaurants so far...
...
Created 50 restaurants successfully, 0 failed
Bootstrap data creation completed!

Starting order simulation...
Fetched 50 restaurants from catalog-service across 10 cities
Using 50 restaurants for order simulation
...
Order simulation completed! Created: 50, Failed: 0
```

### Verify Restaurants

**Search restaurants:**
```bash
curl http://localhost:8082/api/restaurants/search?name=Restaurant
```

**Get restaurants by city:**
```bash
curl http://localhost:8082/api/restaurants/city/Mumbai
```

**Get restaurant menu:**
```bash
curl http://localhost:8082/api/restaurants/{restaurantId}/menu
```

## Configuration

### Adjust Restaurant Count

Edit `simulation-utility/src/main/resources/application.yml`:

```yaml
simulation:
  bootstrap:
    restaurants: 50  # Change this number
```

### Adjust Menu Items per Restaurant

Edit `BootstrapService.createMenuItems()`:

```java
int itemCount = faker.random().nextInt(5, 15); // Change range here
```

## Benefits

1. **Realistic Data**: Orders reference actual restaurants in the database
2. **Searchable**: Restaurants can be searched via catalog-service API
3. **Complete Menus**: Each restaurant has multiple menu items
4. **Geographic Distribution**: Restaurants across multiple cities in Maharashtra
5. **Variety**: Different cuisine types and ratings

## Troubleshooting

### No Restaurants Created

**Check:**
1. Is catalog-service running on port 8082?
2. Is MongoDB running and accessible?
3. Check simulation utility logs for errors

**Solution:**
```bash
# Check catalog-service health
curl http://localhost:8082/actuator/health

# Check MongoDB connection
docker ps | grep mongo
```

### Orders Use Fallback IDs

**Symptom**: Log shows "Could not fetch restaurants from catalog-service"

**Check:**
1. Catalog-service is running
2. Restaurants were created successfully
3. Network connectivity between services

**Solution:**
- Ensure catalog-service is started before simulation utility
- Wait a few seconds after bootstrap completes before order simulation starts
- Check catalog-service logs for errors

### Restaurant Search Returns Empty

**Check:**
1. Restaurants were actually created (check logs)
2. MongoDB has data:
   ```bash
   docker exec -it swifteats-mongodb mongosh
   use swifteats_catalog
   db.restaurants.countDocuments()
   ```

## Next Steps

1. **Enhanced Menu Items**: Use actual menu items from restaurants when creating orders
2. **Restaurant Validation**: Validate restaurant exists before creating order
3. **City-based Orders**: Create orders for restaurants in customer's city
4. **Menu Item Selection**: Select menu items from the restaurant's actual menu
