# SwiftEats - High-Performance Food Delivery Platform

A production-ready, event-driven microservices architecture for food delivery in Maharashtra, built with Java 17, Spring Boot 3.x, RabbitMQ, PostgreSQL, MongoDB, and Redis.

## 🏗️ Architecture Overview

SwiftEats consists of three core microservices:

1. **order-service** (Port 8081): Handles order placement and lifecycle using PostgreSQL with Transactional Outbox pattern for reliable RabbitMQ messaging
2. **catalog-service** (Port 8082): Manages restaurant catalog and menu items using MongoDB with Redis caching for <200ms P99 latency
3. **tracking-service** (Port 8083): Ingests GPS data (2k events/sec peak) using Redis Geospatial for real-time delivery tracking

## 🚀 Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.8+
- Docker and Docker Compose

### Step 1: Start Infrastructure

Start all required infrastructure services (PostgreSQL, MongoDB, Redis, RabbitMQ):

```bash
docker-compose up -d
```

This will start:
- PostgreSQL on port 5432
- MongoDB on port 27017
- Redis on port 6379
- RabbitMQ on ports 5672 (AMQP) and 15672 (Management UI)

### Step 2: Build the Project

Build all microservices and the simulation utility:

```bash
mvn clean install
```

### Step 3: Run the Services

Start each service in separate terminals:

**Terminal 1 - Order Service:**
```bash
cd order-service
mvn spring-boot:run
```

**Terminal 2 - Catalog Service:**
```bash
cd catalog-service
mvn spring-boot:run
```

**Terminal 3 - Tracking Service:**
```bash
cd tracking-service
mvn spring-boot:run
```

**Terminal 4 - Simulation Utility:**
```bash
cd simulation-utility
mvn spring-boot:run
```

The simulation utility will automatically:
- Create 50 dummy customers in the Order DB
- Create 50 dummy drivers in the Tracking Redis store
- Create 50 restaurants with menu items in the Catalog MongoDB
- Trigger 50 unique orders across customers using real restaurant data
- Start GPS simulation with 50 drivers sending location updates every 5 seconds

### Step 4: Verify Services

- Order Service: http://localhost:8081/actuator/health
- Catalog Service: http://localhost:8082/actuator/health
- Tracking Service: http://localhost:8083/actuator/health
- RabbitMQ Management: http://localhost:15672 (username: swifteats, password: swifteats123)

## 📊 Running the 50-Driver Simulation

The simulation utility is configured via `simulation-utility/src/main/resources/application.yml`:

```yaml
simulation:
  enabled: true
  bootstrap:
    customers: 50
    drivers: 50
    restaurants: 50  # Creates 50 restaurants with menu items
  orders:
    count: 50
  gps:
    enabled: true
    update-interval-seconds: 5
    total-updates-per-second: 10
```

### Simulation Features

1. **Bootstrap Data**: 
   - Creates 50 customers in Order DB
   - Creates 50 drivers in Tracking Redis
   - Creates 50 restaurants with 5-15 menu items each in Catalog MongoDB
2. **Order Simulator**: Automatically creates 50 orders across customers using real restaurant data
3. **GPS Simulator**: Continuously updates driver locations every 5 seconds

### Monitoring the Simulation

- **View Orders**: `GET http://localhost:8081/api/orders`
- **View Restaurants**: `GET http://localhost:8082/api/restaurants/city/Mumbai`
- **Search Restaurants**: `GET http://localhost:8082/api/restaurants/search?name=Restaurant`
- **View Driver Locations**: `GET http://localhost:8083/api/tracking/drivers`
- **Find Nearby Drivers**: `GET http://localhost:8083/api/tracking/nearby?latitude=19.0760&longitude=72.8777&radiusKm=5.0`
- **RabbitMQ Events**: Check RabbitMQ Management UI at http://localhost:15672

## 🛠️ Configuration

### Disabling Simulation

To disable the simulation utility, set in `application.yml`:

```yaml
simulation:
  enabled: false
```

### Database Configuration

All database connections are configured in each service's `application.yml`. Default credentials:
- PostgreSQL: `swifteats/swifteats123`
- MongoDB: `swifteats/swifteats123`
- Redis: No authentication (default)
- RabbitMQ: `swifteats/swifteats123`

## 📁 Project Structure

```
swifteats-platform/
├── common-library/          # Shared events and DTOs
├── order-service/           # Order management service
├── catalog-service/         # Restaurant catalog service
├── tracking-service/        # GPS tracking service
├── simulation-utility/      # Data simulation for testing
├── docker-compose.yml       # Infrastructure setup
└── pom.xml                  # Parent POM
```

See [PROJECT_STRUCTURE.md](PROJECT_STRUCTURE.md) for detailed structure.

## 🏛️ Architecture Details

For comprehensive documentation, see:
- [ARCHITECTURE.md](ARCHITECTURE.md) - Design decisions and trade-offs
- [API-SPECIFICATION.yml](API-SPECIFICATION.yml) - OpenAPI specification
- [CHAT_HISTORY.md](CHAT_HISTORY.md) - Design journey and AI collaboration
- [FIXES_SUMMARY.md](FIXES_SUMMARY.md) - Complete summary of all fixes and improvements
- [TESTING_GUIDE.md](TESTING_GUIDE.md) - Comprehensive testing instructions

## 🧪 Testing

### Manual Testing

1. **Create an Order:**
```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "<customer-id>",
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
    "deliveryAddress": "123 Main St, Mumbai, Maharashtra"
  }'
```

2. **Get Restaurants:**
```bash
curl http://localhost:8082/api/restaurants/city/Mumbai
```

3. **Update Driver Location:**
```bash
curl -X POST http://localhost:8083/api/tracking/location \
  -H "Content-Type: application/json" \
  -d '{
    "driverId": "<driver-id>",
    "latitude": 19.0760,
    "longitude": 72.8777
  }'
```

## 🔧 Troubleshooting

For detailed troubleshooting guides, see:
- [TRACKING_SERVICE_TROUBLESHOOTING.md](TRACKING_SERVICE_TROUBLESHOOTING.md) - Tracking service API issues
- [TROUBLESHOOTING_POSTGRES.md](TROUBLESHOOTING_POSTGRES.md) - PostgreSQL connection issues
- [TROUBLESHOOTING_ORDER_SIMULATION.md](TROUBLESHOOTING_ORDER_SIMULATION.md) - Order simulation issues
- [FIXES_SUMMARY.md](FIXES_SUMMARY.md) - Complete summary of all fixes

### Services won't start

1. Ensure Docker containers are running: `docker-compose ps`
2. Check service logs for connection errors
3. Verify ports are not already in use
4. **Note**: PostgreSQL uses port 5433 (host) to avoid conflicts

### Simulation not working

1. Ensure `simulation.enabled=true` in `simulation-utility/application.yml`
2. Check that all services are running before starting simulation utility
3. Verify database connections are successful
4. Ensure restaurants are being created (check catalog-service)

### RabbitMQ connection issues

1. Check RabbitMQ is running: `docker ps | grep rabbitmq`
2. Verify credentials in `application.yml`
3. Check RabbitMQ Management UI at http://localhost:15672

## 📝 License

This project is part of the SwiftEats platform demonstration.

## 🤝 Contributing

This is a demonstration project. For production use, consider:
- Adding comprehensive unit and integration tests
- Implementing proper security (JWT, OAuth2)
- Adding API rate limiting
- Implementing circuit breakers for resilience
- Adding distributed tracing (Zipkin/Jaeger)
- Setting up monitoring and alerting (Prometheus/Grafana)
