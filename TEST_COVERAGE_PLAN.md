# Test Coverage Improvement Plan

## Overview

This document outlines the comprehensive test coverage plan for all three SwiftEats microservices.

## Test Coverage Goals

- **Target**: >80% line coverage for all services
- **Focus Areas**: Controllers, Services, and Repository layers
- **Test Types**: Unit tests with mocking, and integration tests where appropriate

## Test Structure

### Order Service Tests
- `OrderControllerTest` - REST endpoint tests
- `OrderServiceTest` - Business logic tests
- `PaymentServiceTest` - Payment processing tests
- `OutboxEventPublisherTest` - Event publishing tests

### Catalog Service Tests
- `RestaurantControllerTest` - REST endpoint tests
- `RestaurantServiceTest` - Business logic and caching tests
- `GlobalExceptionHandlerTest` - Exception handling tests

### Tracking Service Tests
- `TrackingControllerTest` - REST endpoint tests
- `TrackingServiceTest` - GPS tracking logic tests
- `GlobalExceptionHandlerTest` - Exception handling tests

## JaCoCo Configuration

JaCoCo plugin has been added to:
- Parent POM (plugin management)
- All service POM files

## Running Tests and Generating Reports

```bash
# Run all tests with coverage
mvn clean test

# Generate coverage report
mvn jacoco:report

# View reports at:
# order-service/target/site/jacoco/index.html
# catalog-service/target/site/jacoco/index.html
# tracking-service/target/site/jacoco/index.html
```

## Coverage Metrics

Reports will include:
- **Line Coverage**: Percentage of lines executed
- **Branch Coverage**: Percentage of branches executed
- **Method Coverage**: Percentage of methods executed
- **Class Coverage**: Percentage of classes executed
