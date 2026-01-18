# SwiftEats Design Journey & AI Collaboration

This document summarizes the design decisions, iterations, and AI collaboration process in building the SwiftEats platform.

## Initial Requirements

The project started with clear requirements:
- Build a production-ready, event-driven microservices architecture
- Use Java 17, Spring Boot 3.x, RabbitMQ, PostgreSQL, MongoDB, and Redis
- Create three core microservices: order-service, catalog-service, tracking-service
- Implement a simulation utility for local testing
- Achieve specific performance targets (<200ms P99 latency, 2k events/sec)

## Design Iterations

### Phase 1: Architecture Foundation

**Decision**: Multi-module Maven project with parent POM
- **Rationale**: Centralized dependency management, easier builds
- **Implementation**: Created parent pom.xml with shared Spring Boot version

**Decision**: Common library for shared events/DTOs
- **Rationale**: Type safety, consistency across services
- **Implementation**: common-library module with event classes and DTOs

### Phase 2: Order Service Design

**Decision**: Transactional Outbox pattern
- **Rationale**: Ensure reliable event publishing even if RabbitMQ is down
- **Implementation**: 
  - OutboxEvent entity in PostgreSQL
  - Scheduled polling every 5 seconds
  - Batch processing (10 events per batch)

**Decision**: Non-blocking payment processing
- **Rationale**: Don't block order creation if payment service is unavailable
- **Implementation**: Async payment service with RabbitMQ fallback

### Phase 3: Catalog Service Design

**Decision**: MongoDB for document storage
- **Rationale**: Flexible schema for restaurant/menu data
- **Implementation**: Embedded menu items in restaurant documents

**Decision**: Redis caching with 5-minute TTL
- **Rationale**: Achieve <200ms P99 latency target
- **Implementation**: Spring Cache with Redis, cache-aside pattern

### Phase 4: Tracking Service Design

**Decision**: Redis Geospatial for location storage
- **Rationale**: Efficient proximity searches, built-in distance calculations
- **Implementation**: Single sorted set for all driver locations

**Decision**: TTL-based cleanup
- **Rationale**: Automatic removal of stale location data
- **Implementation**: 1-hour TTL on location keys

### Phase 5: Simulation Utility

**Decision**: Standalone module for simulation
- **Rationale**: Separation of concerns, can be disabled in production
- **Implementation**: simulation-utility module with bootstrap and simulation services

**Decision**: CommandLineRunner for automatic execution
- **Rationale**: Runs automatically on startup, configurable via properties
- **Implementation**: Three services with @Order annotations for execution sequence

## Key Design Patterns Used

1. **Transactional Outbox**: Reliable event publishing
2. **Cache-Aside**: Application-managed caching
3. **Repository Pattern**: Data access abstraction
4. **Service Layer**: Business logic separation
5. **DTO Pattern**: API boundary objects

## Technology Trade-offs

### PostgreSQL vs MongoDB for Orders
- **Chose PostgreSQL**: ACID compliance, strong consistency
- **Trade-off**: Less flexible schema, but critical for financial data

### Redis Geospatial vs Custom Solution
- **Chose Redis Geospatial**: Built-in, optimized, proven
- **Trade-off**: Limited to 2D, but sufficient for food delivery

### RabbitMQ vs Kafka
- **Chose RabbitMQ**: Simpler setup, good Spring integration
- **Trade-off**: Lower throughput than Kafka, but sufficient for current needs

## Performance Optimizations

1. **Connection Pooling**: Tuned for expected load
2. **Caching Strategy**: 5-minute TTL for catalog data
3. **Batch Processing**: Outbox events processed in batches

## Challenges Encountered

### Challenge 1: Service Dependencies
**Problem**: Simulation utility needs to access order-service entities
**Solution**: Entity scanning configuration, shared entity classes

### Challenge 2: GPS Simulation Realism
**Problem**: Need realistic driver movement patterns
**Solution**: Movement vectors with speed/heading, boundary constraints

### Challenge 3: Event Serialization
**Problem**: Ensure events are properly serialized for RabbitMQ
**Solution**: Jackson JSON serialization, explicit message converter

### Challenge 4: Parameter Binding Issues
**Problem**: Spring couldn't bind request parameters in catalog and tracking services
**Solution**: 
- Added `maven.compiler.parameters=true` to preserve parameter names
- Explicitly specified parameter names in `@RequestParam` annotations
- Fixed in catalog-service and tracking-service

### Challenge 5: Restaurant Data Missing
**Problem**: No restaurant data in catalog service, search API returned empty
**Solution**: 
- Added restaurant bootstrap to simulation utility (50 restaurants with menus)
- Updated OrderSimulator to fetch and use real restaurant IDs
- Created restaurants via catalog-service REST API

### Challenge 6: Tracking Service APIs Not Working
**Problem**: Tracking service APIs failing with errors
**Solution**:
- Added GlobalExceptionHandler for proper error handling
- Fixed parameter binding issues
- Added input validation in service layer
- Improved error messages and logging

### Challenge 7: Jackson LocalDateTime Serialization
**Problem**: Outbox events failing with LocalDateTime serialization error
**Solution**: Explicitly configured ObjectMapper with JavaTimeModule

### Challenge 8: Redis Bean Conflicts
**Problem**: Multiple RedisTemplate beans causing ambiguity
**Solution**: Added @Primary annotation to custom redisTemplate beans

### Challenge 9: CustomerRepository Duplicate Bean
**Problem**: Duplicate CustomerRepository bean definition
**Solution**: Removed duplicate, used order-service repository directly

## Recent Fixes and Improvements (Latest Session)

### Restaurant Bootstrap Enhancement
- **Added**: 50 restaurants with complete menu data (5-15 items per restaurant)
- **Updated**: OrderSimulator to fetch and use real restaurant IDs
- **Result**: Restaurant search API now returns data, orders reference real restaurants

### Tracking Service API Fixes
- **Added**: GlobalExceptionHandler for proper error handling
- **Fixed**: Parameter binding issues with compiler parameters
- **Added**: Input validation for coordinates and driver IDs
- **Improved**: Error messages and logging
- **Result**: All tracking APIs now work correctly

### Catalog Service Search API Fixes
- **Fixed**: Parameter binding with explicit parameter names
- **Added**: GlobalExceptionHandler
- **Improved**: Search with regex escaping and fallback mechanism
- **Result**: Search API handles all query types correctly

### Order Service Improvements
- **Fixed**: Lambda variable scope issue
- **Fixed**: Jackson LocalDateTime serialization
- **Added**: Restaurant-Order relationship endpoint
- **Result**: Orders create successfully, events serialize correctly

### Configuration Fixes
- **Changed**: PostgreSQL port to 5433 to avoid conflicts
- **Fixed**: Redis bean conflicts with @Primary annotation
- **Fixed**: CustomerRepository duplicate bean issue
- **Added**: Connection pool settings for better reliability
- **Cleaned**: Application YAML configurations

## Future Enhancements Identified

1. **Security**: Add JWT authentication, OAuth2
2. **Monitoring**: Distributed tracing, metrics collection
3. **Resilience**: Circuit breakers, retry policies
4. **API Gateway**: Centralized routing, rate limiting
5. **Service Discovery**: Dynamic service registration
6. **Load Testing**: Validate 2k events/sec and <200ms P99 latency targets

## Documentation Approach

Comprehensive documentation was created:
- **README.md**: Quick start guide
- **PROJECT_STRUCTURE.md**: Detailed folder structure
- **ARCHITECTURE.md**: Design decisions and trade-offs
- **API-SPECIFICATION.yml**: OpenAPI specification
- **CHAT_HISTORY.md**: This document
- **TESTING_GUIDE.md**: Comprehensive testing instructions
- **POSTMAN_COLLECTION_GUIDE.md**: Postman collection usage
- **TRACKING_SERVICE_TROUBLESHOOTING.md**: Tracking service fixes and testing
- **RESTAURANT_BOOTSTRAP_UPDATE.md**: Restaurant bootstrap details
- **RESTAURANT_ORDER_RELATIONSHIP.md**: Restaurant-Order relationship explanation
- **FIXES_SUMMARY.md**: Complete summary of all fixes
- **TROUBLESHOOTING_POSTGRES.md**: PostgreSQL troubleshooting guide
- **TROUBLESHOOTING_ORDER_SIMULATION.md**: Order simulation troubleshooting

## Lessons Learned

1. **Start with Infrastructure**: Docker Compose setup early for local development
2. **Common Library First**: Define events/DTOs before building services
3. **Simulation Early**: Test data generation helps validate architecture
4. **Documentation Parallel**: Write docs as you build, not after

## Conclusion

The SwiftEats platform demonstrates a production-ready microservices architecture with:
- Clear service boundaries
- Reliable event-driven communication
- Performance optimizations
- Comprehensive documentation
- Local testing capabilities
- Robust error handling
- Complete data simulation

The design prioritizes reliability, performance, and maintainability while remaining flexible for future enhancements.

## Current Status

All services are now:
- ✅ Compiling successfully
- ✅ Running without errors
- ✅ Handling API requests correctly
- ✅ Providing proper error messages
- ✅ Supporting full simulation workflow (50 customers, 50 drivers, 50 restaurants, 50 orders)
- ✅ Fully documented with troubleshooting guides

The platform is ready for local development and testing, with all major issues resolved and comprehensive documentation in place.
