# Restaurant-Order Relationship

## Current Design

### Relationship Type
**Logical Relationship**: One-to-Many (1:N)
- One Restaurant can have many Orders
- One Order belongs to one Restaurant

### Physical Implementation

#### Order Entity (PostgreSQL - order-service)
```java
@Column(nullable = false)
private String restaurantId;  // Reference to restaurant
```

#### Restaurant Entity (MongoDB - catalog-service)
```java
// No direct reference to orders (by design)
// Restaurant doesn't know about orders
```

## Architecture Decision

### Why No Database Foreign Key?

1. **Microservices Separation**: 
   - Orders are in PostgreSQL (order-service)
   - Restaurants are in MongoDB (catalog-service)
   - Different databases = no foreign key constraints possible

2. **Loose Coupling**:
   - Services are independent
   - Restaurant service doesn't need to know about orders
   - Order service only needs restaurant ID, not full restaurant data

3. **Scalability**:
   - Each service can scale independently
   - No cross-database joins needed
   - Better performance (no distributed transactions)

## Current Relationship Flow

```
┌─────────────────┐         ┌─────────────────┐
│   Restaurant    │         │      Order      │
│  (MongoDB)      │         │  (PostgreSQL)   │
│                 │         │                 │
│  id: "rest-001" │◄────────│ restaurantId:   │
│  name: "Spice"  │         │   "rest-001"    │
│  ...            │         │  customerId:    │
└─────────────────┘         │   "cust-001"    │
                            │  ...            │
                            └─────────────────┘
```

## Querying Orders by Restaurant

### Available Methods

**Order Repository** (`order-service`):
```java
List<Order> findByRestaurantId(String restaurantId);
```

**Usage**:
```java
// Get all orders for a restaurant
List<Order> orders = orderRepository.findByRestaurantId("rest-001");
```

## Data Consistency

### Current State
- **No validation**: Order can reference non-existent restaurant
- **No cascade**: Deleting restaurant doesn't affect orders
- **Eventual consistency**: Restaurant data may change after order creation

### Recommended Enhancements

#### Option 1: Add Validation (Recommended)
Validate restaurant exists before creating order:

```java
// In OrderService.createOrder()
// Call catalog-service to verify restaurant exists
// If not found, throw exception
```

#### Option 2: Store Restaurant Snapshot
Store restaurant name/address in order for historical accuracy:

```java
@Column(nullable = false)
private String restaurantId;

@Column(nullable = false)
private String restaurantName;  // Snapshot at order time

@Column(nullable = false)
private String restaurantAddress; // Snapshot at order time
```

#### Option 3: Event-Driven Updates
When restaurant is updated, publish event to update related orders (if needed).

## API Endpoints

### Get Orders by Restaurant

**Endpoint**: `GET /api/orders/restaurant/{restaurantId}`

**Implementation** (to be added):
```java
@GetMapping("/restaurant/{restaurantId}")
public ResponseEntity<List<Order>> getOrdersByRestaurant(@PathVariable String restaurantId) {
    List<Order> orders = orderService.getOrdersByRestaurantId(restaurantId);
    return ResponseEntity.ok(orders);
}
```

## Best Practices

### 1. Restaurant ID Validation
Before creating an order, validate the restaurant exists:

```java
// Option: Call catalog-service REST API
// Option: Cache restaurant IDs in Redis
// Option: Use event-driven validation
```

### 2. Historical Data
For completed orders, consider storing restaurant snapshot:
- Restaurant name (may change)
- Restaurant address (may change)
- Menu item details (prices may change)

### 3. Querying Patterns
- **Order → Restaurant**: Use `restaurantId` to query catalog-service
- **Restaurant → Orders**: Query order-service by `restaurantId`
- **No joins**: Always query services separately

## Example: Getting Restaurant Details for an Order

```java
// In order-service or API gateway
Order order = orderRepository.findById(orderId).orElseThrow();

// Call catalog-service
Restaurant restaurant = restTemplate.getForObject(
    "http://catalog-service/api/restaurants/" + order.getRestaurantId(),
    Restaurant.class
);
```

## Summary

| Aspect | Current State | Notes |
|--------|--------------|-------|
| **Relationship Type** | 1:N (One Restaurant, Many Orders) | Logical relationship |
| **Physical Link** | `restaurantId` String in Order | No foreign key |
| **Validation** | None | Restaurant ID not validated |
| **Query Support** | `findByRestaurantId()` | Available in OrderRepository |
| **Data Consistency** | Eventual | No real-time validation |
| **Cross-Service Query** | Manual REST calls | No automatic joins |

## Recommendations

1. **Add Restaurant Validation**: Validate restaurant exists before order creation
2. **Add Restaurant Snapshot**: Store restaurant name/address in order for history
3. **Add API Endpoint**: `GET /api/orders/restaurant/{restaurantId}`
4. **Consider Caching**: Cache restaurant IDs/names in Redis for faster validation
