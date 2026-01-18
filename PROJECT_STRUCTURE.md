# SwiftEats Project Structure

This document explains the folder structure and service boundaries of the SwiftEats platform.

## Root Structure

```
swifteats-platform/
├── pom.xml                      # Parent Maven POM
├── docker-compose.yml           # Infrastructure services
├── README.md                    # Quick start guide
├── PROJECT_STRUCTURE.md         # This file
├── ARCHITECTURE.md              # Architecture documentation
├── API-SPECIFICATION.yml        # OpenAPI specification
├── CHAT_HISTORY.md             # Design journey
│
├── common-library/              # Shared library module
│   ├── pom.xml
│   └── src/main/java/com/swifteats/common/
│       ├── events/              # Event classes for messaging
│       │   ├── OrderCreatedEvent.java
│       │   ├── OrderStatusUpdatedEvent.java
│       │   └── LocationUpdateEvent.java
│       └── dto/                 # Data Transfer Objects
│           ├── OrderDTO.java
│           └── LocationDTO.java
│
├── order-service/               # Order Management Service (Port 8081)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/swifteats/order/
│       │   ├── OrderServiceApplication.java
│       │   ├── config/          # Configuration classes
│       │   │   ├── RabbitMQConfig.java
│       │   │   └── AppConfig.java
│       │   ├── controller/      # REST controllers
│       │   │   └── OrderController.java
│       │   ├── entity/          # JPA entities
│       │   │   ├── Order.java
│       │   │   ├── OrderItem.java
│       │   │   ├── OutboxEvent.java
│       │   │   └── Customer.java
│       │   ├── repository/      # Data access layer
│       │   │   ├── OrderRepository.java
│       │   │   ├── OutboxEventRepository.java
│       │   │   └── CustomerRepository.java
│       │   └── service/         # Business logic
│       │       ├── OrderService.java
│       │       ├── PaymentService.java
│       │       └── OutboxEventPublisher.java
│       └── resources/
│           └── application.yml  # Service configuration
│
├── catalog-service/             # Catalog Service (Port 8082)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/swifteats/catalog/
│       │   ├── CatalogServiceApplication.java
│       │   ├── config/
│       │   │   └── CacheConfig.java
│       │   ├── controller/
│       │   │   └── RestaurantController.java
│       │   ├── entity/          # MongoDB documents
│       │   │   ├── Restaurant.java
│       │   │   └── MenuItem.java
│       │   ├── repository/
│       │   │   └── RestaurantRepository.java
│       │   └── service/
│       │       └── RestaurantService.java
│       └── resources/
│           └── application.yml
│
├── tracking-service/            # Tracking Service (Port 8083)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/swifteats/tracking/
│       │   ├── TrackingServiceApplication.java
│       │   ├── config/
│       │   │   └── RedisConfig.java
│       │   ├── controller/
│       │   │   └── TrackingController.java
│       │   ├── entity/
│       │   │   ├── DriverLocation.java
│       │   │   └── Driver.java
│       │   └── service/
│       │       └── TrackingService.java
│       └── resources/
│           └── application.yml
│
└── simulation-utility/          # Simulation Utility (Port 8085)
    ├── pom.xml
    └── src/main/
        ├── java/com/swifteats/simulation/
        │   ├── SimulationUtilityApplication.java
        │   ├── config/
        │   │   └── SimulationConfig.java
        │   ├── repository/
        │   │   └── CustomerRepository.java
        │   └── service/
        │       ├── BootstrapService.java      # Creates 50 customers & drivers
        │       ├── OrderSimulator.java         # Simulates 50 orders
        │       └── GPSSimulator.java           # GPS updates every 5 seconds
        └── resources/
            └── application.yml
```

## Service Boundaries

### order-service
**Responsibility**: Order lifecycle management
- **Database**: PostgreSQL
- **Pattern**: Transactional Outbox for reliable messaging
- **Key Features**:
  - Order creation and status updates
  - Payment processing (with RabbitMQ fallback)
  - Event publishing via Transactional Outbox
  - Customer management

**Dependencies**:
- PostgreSQL for persistence
- RabbitMQ for event publishing
- Common library for events/DTOs

### catalog-service
**Responsibility**: Restaurant and menu catalog
- **Database**: MongoDB
- **Cache**: Redis (5-minute TTL)
- **Performance Target**: <200ms P99 latency
- **Key Features**:
  - Restaurant browsing by city/cuisine
  - Menu item retrieval
  - Search functionality
  - Redis caching for performance

**Dependencies**:
- MongoDB for document storage
- Redis for caching
- Common library for DTOs

### tracking-service
**Responsibility**: Real-time GPS tracking
- **Storage**: Redis Geospatial
- **Throughput**: 2k events/sec peak
- **Key Features**:
  - Driver location updates
  - Nearby driver search
  - Distance calculations
  - Real-time tracking

**Dependencies**:
- Redis for geospatial data
- Common library for DTOs

### simulation-utility
**Responsibility**: Test data generation
- **Purpose**: Local testing and demonstration
- **Key Features**:
  - Bootstrap 50 customers and 50 drivers
  - Simulate 50 orders
  - Continuous GPS updates (every 5 seconds)

**Dependencies**:
- PostgreSQL (for customers)
- Redis (for drivers)
- HTTP clients to call other services

## Module Dependencies

```
swifteats-platform (parent)
│
├── common-library (no dependencies on other modules)
│
├── order-service
│   └── depends on: common-library
│
├── catalog-service
│   └── depends on: common-library
│
├── tracking-service
│   └── depends on: common-library
│
└── simulation-utility
    └── depends on: common-library, order-service entities
```

## Data Flow

1. **Order Creation Flow**:
   - Client → order-service → PostgreSQL (Order + OutboxEvent)
   - OutboxEventPublisher → RabbitMQ → Other services

2. **Catalog Browsing Flow**:
   - Client → catalog-service → Redis Cache (if hit) OR MongoDB (if miss)
   - Cache miss → MongoDB → Redis Cache → Client

3. **GPS Tracking Flow**:
   - Driver → tracking-service → Redis Geospatial
   - Client → tracking-service → Redis Geospatial → Client

## Configuration Files

Each service has its own `application.yml` with:
- Server port
- Database connections
- Service-specific settings
- Performance tuning parameters

The `docker-compose.yml` at root defines all infrastructure services.
