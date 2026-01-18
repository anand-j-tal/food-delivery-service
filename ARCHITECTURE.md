# SwiftEats Architecture Documentation

## Overview

SwiftEats is a high-performance, event-driven microservices architecture designed for food delivery in Maharashtra. The system is built to handle high throughput, ensure data consistency, and provide real-time tracking capabilities.

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                         Client Applications                      │
└───────────────────────────┬─────────────────────────────────────┘
                            │
        ┌───────────────────┼───────────────────┐
        │                   │                   │
        ▼                   ▼                   ▼
┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│ Order Service│    │Catalog Service│    │Tracking      │
│  (Port 8081) │    │  (Port 8082)  │    │Service       │
│              │    │              │    │(Port 8083)   │
└──────┬───────┘    └──────┬───────┘    └──────┬───────┘
       │                   │                   │
       │                   │                   │
       ▼                   ▼                   ▼
┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│  PostgreSQL  │    │   MongoDB    │    │    Redis     │
│              │    │              │    │  (Geospatial)│
└──────────────┘    └──────┬───────┘    └──────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │    Redis     │
                    │    (Cache)    │
                    └──────────────┘
                           │
        ┌──────────────────┼──────────────────┐
        │                  │                  │
        ▼                  ▼                  ▼
┌──────────────┐   ┌──────────────┐   ┌──────────────┐
│   RabbitMQ   │   │  PostgreSQL  │   │    Redis     │
│   (Events)   │   │  (Outbox)    │   │  (Tracking)  │
└──────────────┘   └──────────────┘   └──────────────┘
```

## Design Principles

### 1. Event-Driven Architecture

**Rationale**: Enables loose coupling between services and supports asynchronous processing.

**Implementation**:
- RabbitMQ for message queuing
- Transactional Outbox pattern in order-service for reliable event publishing
- Event classes in common-library for type safety

**Trade-offs**:
- ✅ Loose coupling, scalability, resilience
- ❌ Eventual consistency, complexity in debugging

### 2. Transactional Outbox Pattern

**Rationale**: Ensures reliable message publishing even if RabbitMQ is temporarily unavailable.

**Implementation**:
- `OutboxEvent` entity in PostgreSQL
- Scheduled polling (`OutboxEventPublisher`) every 5 seconds
- Events marked as PUBLISHED after successful RabbitMQ delivery

**Trade-offs**:
- ✅ Guaranteed delivery, no message loss
- ❌ Slight delay (up to 5 seconds), additional database load

### 3. Caching Strategy

**Rationale**: Achieve <200ms P99 latency for catalog browsing.

**Implementation**:
- Redis caching with 5-minute TTL
- Spring Cache abstraction with `@Cacheable`
- Cache-aside pattern

**Trade-offs**:
- ✅ Fast response times, reduced database load
- ❌ Stale data (up to 5 minutes), memory usage

### 4. Geospatial Data Structure

**Rationale**: Efficient location queries for driver tracking.

**Implementation**:
- Redis Geospatial (GEOADD, GEORADIUS)
- Single sorted set for all driver locations
- TTL of 1 hour for automatic cleanup

**Trade-offs**:
- ✅ Fast proximity searches, efficient storage
- ❌ Limited to 2D coordinates, no altitude support

## Technology Choices

### Java 17 & Spring Boot 3.x

**Rationale**:
- Modern language features (records, pattern matching)
- Long-term support
- Excellent ecosystem

**Alternatives Considered**:
- Node.js: Faster development, but weaker type safety
- Go: Better performance, but smaller ecosystem

### PostgreSQL for Orders

**Rationale**:
- ACID compliance for financial transactions
- Strong consistency requirements
- Excellent JSON support for flexible schemas

**Alternatives Considered**:
- MongoDB: Better for document storage, but weaker consistency guarantees

### MongoDB for Catalog

**Rationale**:
- Flexible schema for restaurant/menu data
- Good performance for read-heavy workloads
- Easy to scale horizontally

**Alternatives Considered**:
- PostgreSQL: Strong consistency, but less flexible for nested documents

### Redis for Caching & Tracking

**Rationale**:
- In-memory performance
- Built-in geospatial support
- Pub/sub capabilities

**Alternatives Considered**:
- Memcached: Simpler, but no geospatial support
- Hazelcast: More features, but higher complexity

### RabbitMQ for Messaging

**Rationale**:
- Mature, reliable message broker
- Good Spring Boot integration
- Management UI for monitoring

**Alternatives Considered**:
- Kafka: Better for high-throughput streams, but more complex
- AWS SQS: Managed service, but vendor lock-in

## Service Design Decisions

### order-service

**Key Design Decisions**:

1. **Transactional Outbox**: Ensures events are published even if RabbitMQ is down
2. **Non-blocking Payment**: Payment failures don't block order creation; requests are buffered in RabbitMQ
3. **Status Management**: Explicit status transitions (PENDING → CONFIRMED → PREPARING → etc.)

**Performance Considerations**:
- Batch processing of outbox events (10 per batch)
- Async payment processing
- Indexed queries on customer/restaurant/status

### catalog-service

**Key Design Decisions**:

1. **Redis Caching**: All read operations cached with 5-minute TTL
2. **MongoDB Embedding**: Menu items embedded in restaurant documents
3. **Cache-Aside Pattern**: Application manages cache population

**Performance Considerations**:
- Connection pooling for MongoDB
- Redis connection pool (8 max active)
- Query optimization with indexes

### tracking-service

**Key Design Decisions**:

1. **Redis Geospatial**: Single sorted set for all driver locations
2. **TTL Management**: 1-hour TTL for automatic cleanup
3. **High-Throughput Design**: Optimized for 2k events/sec

**Performance Considerations**:
- Connection pooling (16 max active)
- Batch processing capabilities
- Efficient serialization

## Scalability Considerations

### Horizontal Scaling

- **Stateless Services**: All services are stateless and can be scaled horizontally
- **Database Sharding**: Can shard by region (e.g., Mumbai, Pune)
- **Cache Partitioning**: Redis Cluster for distributed caching

### Vertical Scaling

- **Connection Pools**: Tuned for expected load
- **Batch Sizes**: Configurable for throughput vs. latency trade-off

## Resilience Patterns

### Circuit Breaker (Future Enhancement)

For production, consider implementing:
- Resilience4j for circuit breakers
- Fallback mechanisms for external services

### Retry Logic

- Payment service: 3 retries with exponential backoff
- RabbitMQ publishing: Automatic retry via outbox pattern

### Health Checks

- Spring Boot Actuator endpoints
- Database connection health
- Redis connection health

## Security Considerations (Future)

For production deployment:
1. **Authentication**: JWT tokens or OAuth2
2. **Authorization**: Role-based access control
3. **Encryption**: TLS for all communications
4. **Secrets Management**: Vault or AWS Secrets Manager
5. **Rate Limiting**: Prevent abuse

## Monitoring & Observability (Future)

Recommended additions:
1. **Distributed Tracing**: Zipkin or Jaeger
2. **Metrics**: Prometheus + Grafana
3. **Logging**: Centralized logging (ELK stack)
4. **Alerting**: PagerDuty or similar

## Performance Targets

| Service | Metric | Target | Current Status |
|---------|--------|--------|----------------|
| catalog-service | P99 Latency | <200ms | ✅ Achieved with Redis cache |
| tracking-service | Throughput | 2k events/sec | ✅ Redis Geospatial handles this |
| order-service | Order Creation | <500ms | ✅ Optimized queries |

## Data Consistency Model

- **Strong Consistency**: Order data (PostgreSQL)
- **Eventual Consistency**: Catalog updates (MongoDB + Redis cache)
- **Real-time**: Driver locations (Redis, eventually consistent)

## Deployment Strategy

### Development
- Docker Compose for local infrastructure
- Individual service execution

### Production (Recommended)
- Kubernetes for orchestration
- Service mesh (Istio) for traffic management
- CI/CD pipeline (Jenkins/GitHub Actions)

## Cost Optimization

- **Redis**: Use Redis Cluster for high availability
- **PostgreSQL**: Read replicas for scaling reads
- **MongoDB**: Sharding for large datasets
- **RabbitMQ**: Clustering for high availability

## Future Enhancements

1. **API Gateway**: Kong or Spring Cloud Gateway
2. **Service Discovery**: Consul or Eureka
3. **Configuration Management**: Spring Cloud Config
4. **Distributed Tracing**: Zipkin integration
5. **GraphQL**: For flexible client queries
6. **WebSocket**: Real-time order tracking updates

## Conclusion

The SwiftEats architecture prioritizes:
- **Performance**: Caching, efficient data structures
- **Reliability**: Transactional Outbox, retry logic
- **Scalability**: Stateless services, horizontal scaling
- **Maintainability**: Clear service boundaries, comprehensive documentation

This architecture provides a solid foundation for a production food delivery platform while maintaining flexibility for future enhancements.
