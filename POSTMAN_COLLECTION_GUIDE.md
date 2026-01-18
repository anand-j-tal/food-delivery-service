# Postman Collection Guide for SwiftEats

This guide explains how to use the Postman collection for testing SwiftEats APIs.

## Importing the Collection

1. **Open Postman**
2. Click **Import** button (top left)
3. Select **File** tab
4. Choose `SwiftEats_API_Collection.postman_collection.json`
5. Click **Import**

## Collection Structure

The collection is organized into three main folders:

### 1. Order Service (Port 8081)
- Create Order
- Get Order by ID
- Get Orders by Customer
- Update Order Status
- Assign Driver to Order
- Health Check

### 2. Catalog Service (Port 8082)
- Create Restaurant
- Get Restaurant by ID
- Get Restaurants by City
- Get Restaurants by Cuisine
- Search Restaurants
- Get Restaurant Menu
- Get Menu Item
- Update Restaurant
- Health Check

### 3. Tracking Service (Port 8083)
- Update Driver Location
- Get Driver Location
- Find Nearby Drivers
- Get Distance to Location
- Get All Active Drivers
- Remove Driver from Tracking
- Health Check

## Environment Variables

The collection uses the following variables (pre-configured):

| Variable | Default Value | Description |
|----------|---------------|-------------|
| `orderServiceUrl` | `http://localhost:8081` | Order service base URL |
| `catalogServiceUrl` | `http://localhost:8082` | Catalog service base URL |
| `trackingServiceUrl` | `http://localhost:8083` | Tracking service base URL |
| `customerId` | `customer-001` | Sample customer ID |
| `orderId` | (empty) | Will be set after creating an order |
| `restaurantId` | `rest-001` | Sample restaurant ID |
| `driverId` | `driver-001` | Sample driver ID |
| `menuItemId` | `item-001` | Sample menu item ID |

### Updating Variables

1. Click on the collection name
2. Go to **Variables** tab
3. Update values as needed
4. Variables are automatically used in all requests

## Testing Workflow

### Step 1: Health Checks

First, verify all services are running:

1. **Order Service Health Check**
   - Should return: `{"status":"UP"}`

2. **Catalog Service Health Check**
   - Should return: `{"status":"UP"}`

3. **Tracking Service Health Check**
   - Should return: `{"status":"UP"}`

### Step 2: Create Test Data

#### Create a Restaurant

1. Use **Catalog Service > Create Restaurant**
2. Copy the `_id` from response
3. Update `restaurantId` variable in collection

#### Create a Customer (via Simulation or manually)

If using simulation utility, customers are created automatically. Otherwise, you'll need to create one via database or API.

### Step 3: Create an Order

1. Use **Order Service > Create Order**
2. Copy the `id` from response
3. Update `orderId` variable in collection
4. Note the order status (should be `PENDING` or `CONFIRMED`)

### Step 4: Track Order

1. Use **Tracking Service > Update Driver Location**
   - Set `driverId` and `orderId` in request body
   - Use Mumbai coordinates: `19.0760, 72.8777`

2. Use **Tracking Service > Get Driver Location**
   - Verify location is updated

3. Use **Order Service > Assign Driver to Order**
   - This updates order status to `OUT_FOR_DELIVERY`

### Step 5: Update Order Status

Use **Order Service > Update Order Status** to progress through:
- `PENDING` → `CONFIRMED` → `PREPARING` → `READY_FOR_PICKUP` → `OUT_FOR_DELIVERY` → `DELIVERED`

## Example Test Scenarios

### Scenario 1: Complete Order Flow

1. **Create Restaurant** (Catalog Service)
   - Save `restaurantId` from response

2. **Create Order** (Order Service)
   - Use saved `restaurantId`
   - Save `orderId` from response

3. **Update Driver Location** (Tracking Service)
   - Use saved `orderId`

4. **Assign Driver** (Order Service)
   - Use saved `orderId` and a `driverId`

5. **Get Driver Location** (Tracking Service)
   - Verify driver is being tracked

6. **Update Order Status** (Order Service)
   - Change status to `DELIVERED`

### Scenario 2: Restaurant Browsing

1. **Get Restaurants by City** (Catalog Service)
   - City: `Mumbai`
   - Verify response includes restaurants

2. **Get Restaurant Menu** (Catalog Service)
   - Use a `restaurantId` from previous response

3. **Get Menu Item** (Catalog Service)
   - Use `restaurantId` and `menuItemId`

### Scenario 3: Driver Tracking

1. **Update Driver Location** (Tracking Service)
   - Multiple times with different coordinates

2. **Find Nearby Drivers** (Tracking Service)
   - Use Mumbai center: `19.0760, 72.8777`
   - Radius: `5.0` km

3. **Get Distance to Location** (Tracking Service)
   - Calculate distance from driver to destination

## Using Variables in Requests

Variables are referenced using `{{variableName}}` syntax:

- `{{orderServiceUrl}}/api/orders` → `http://localhost:8081/api/orders`
- `{{orderId}}` → Will use the value set in collection variables
- `{{customerId}}` → `customer-001` (default)

## Extracting Values from Responses

### Extract Order ID

1. After creating an order, go to **Tests** tab
2. Add this script:

```javascript
if (pm.response.code === 201) {
    var jsonData = pm.response.json();
    pm.collectionVariables.set("orderId", jsonData.id);
    console.log("Order ID saved: " + jsonData.id);
}
```

### Extract Restaurant ID

1. After creating a restaurant, go to **Tests** tab
2. Add this script:

```javascript
if (pm.response.code === 200) {
    var jsonData = pm.response.json();
    pm.collectionVariables.set("restaurantId", jsonData.id);
    console.log("Restaurant ID saved: " + jsonData.id);
}
```

## Pre-request Scripts

You can add pre-request scripts to generate dynamic data:

### Generate Random Customer ID

```javascript
pm.collectionVariables.set("customerId", "customer-" + Math.floor(Math.random() * 1000));
```

### Generate Random Coordinates (Mumbai area)

```javascript
// Mumbai area coordinates
var lat = 19.0760 + (Math.random() - 0.5) * 0.1;
var lon = 72.8777 + (Math.random() - 0.5) * 0.1;
pm.collectionVariables.set("latitude", lat);
pm.collectionVariables.set("longitude", lon);
```

## Test Scripts

Add validation scripts in the **Tests** tab:

### Basic Response Validation

```javascript
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});

pm.test("Response time is less than 200ms", function () {
    pm.expect(pm.response.responseTime).to.be.below(200);
});
```

### JSON Schema Validation

```javascript
pm.test("Response has required fields", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData).to.have.property('id');
    pm.expect(jsonData).to.have.property('status');
});
```

## Running Collection

### Run Entire Collection

1. Click on collection name
2. Click **Run** button
3. Select requests to run
4. Click **Run SwiftEats Platform API**

### Run Individual Folder

1. Right-click on folder (e.g., "Order Service")
2. Select **Run folder**
3. Configure iterations and delay
4. Click **Run**

## Collection Runner

Use Collection Runner for automated testing:

1. Click **Run** on collection
2. Configure:
   - **Iterations**: Number of times to run
   - **Delay**: Time between requests
   - **Data File**: CSV file with test data (optional)
3. Review results after execution

## Troubleshooting

### Request Fails with Connection Error

- Verify services are running
- Check service URLs in variables
- Verify ports are correct (8081, 8082, 8083)

### 404 Not Found

- Check if endpoint path is correct
- Verify service is running on correct port
- Check application logs

### 500 Internal Server Error

- Check service logs
- Verify database connections
- Check RabbitMQ connection (for order service)

### Variables Not Working

- Ensure variables are set in collection (not environment)
- Check variable names match exactly (case-sensitive)
- Verify variable syntax: `{{variableName}}`

## Best Practices

1. **Start with Health Checks**: Always verify services are up
2. **Use Variables**: Don't hardcode IDs, use variables
3. **Extract IDs**: Automatically extract IDs from responses
4. **Add Tests**: Validate responses with test scripts
5. **Organize Requests**: Use folders to group related requests
6. **Document Requests**: Add descriptions to explain purpose
7. **Save Examples**: Save example responses for reference

## Sample Test Data

### Sample Order Request

```json
{
  "customerId": "customer-001",
  "restaurantId": "rest-001",
  "items": [
    {
      "menuItemId": "item-001",
      "name": "Butter Chicken",
      "quantity": 2,
      "price": 100
    }
  ],
  "totalAmount": 200,
  "deliveryAddress": "123 Main Street, Mumbai, Maharashtra 400001"
}
```

### Sample Restaurant Request

```json
{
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
    }
  ]
}
```

### Sample Location Update

```json
{
  "driverId": "driver-001",
  "latitude": 19.0760,
  "longitude": 72.8777,
  "orderId": "order-001"
}
```

## Additional Resources

- [Postman Documentation](https://learning.postman.com/)
- [SwiftEats API Specification](API-SPECIFICATION.yml)
- [Testing Guide](TESTING_GUIDE.md)
