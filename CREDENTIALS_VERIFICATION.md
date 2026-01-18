# Credentials Verification

This document verifies that all service credentials match the docker-compose.yml configuration.

## Docker Compose Credentials

### PostgreSQL
- **User**: `swifteats`
- **Password**: `swifteats123`
- **Database**: `swifteats_orders`
- **Port**: `5432`

### MongoDB
- **Root User**: `swifteats`
- **Root Password**: `swifteats123`
- **Database**: `swifteats_catalog`
- **Port**: `27017`
- **Auth Source**: `admin`

### Redis
- **No Authentication** (default)
- **Port**: `6379`

### RabbitMQ
- **User**: `swifteats`
- **Password**: `swifteats123`
- **AMQP Port**: `5672`
- **Management UI Port**: `15672`

## Service Configuration Verification

### ✅ order-service (Port 8081)
**File**: `order-service/src/main/resources/application.yml`

- PostgreSQL:
  - URL: `jdbc:postgresql://localhost:5432/swifteats_orders`
  - Username: `swifteats` ✅
  - Password: `swifteats123` ✅

- RabbitMQ:
  - Host: `localhost`
  - Port: `5672`
  - Username: `swifteats` ✅
  - Password: `swifteats123` ✅

### ✅ catalog-service (Port 8082)
**File**: `catalog-service/src/main/resources/application.yml`

- MongoDB:
  - URI: `mongodb://swifteats:swifteats123@localhost:27017/swifteats_catalog?authSource=admin` ✅
  - Username: `swifteats` ✅
  - Password: `swifteats123` ✅
  - Database: `swifteats_catalog` ✅
  - Auth Source: `admin` ✅

- Redis:
  - Host: `localhost`
  - Port: `6379` ✅
  - No authentication ✅

### ✅ tracking-service (Port 8083)
**File**: `tracking-service/src/main/resources/application.yml`

- Redis:
  - Host: `localhost`
  - Port: `6379` ✅
  - No authentication ✅

### ✅ simulation-utility (Port 8085)
**File**: `simulation-utility/src/main/resources/application.yml`

- PostgreSQL:
  - URL: `jdbc:postgresql://localhost:5432/swifteats_orders`
  - Username: `swifteats` ✅
  - Password: `swifteats123` ✅

- Redis:
  - Host: `localhost`
  - Port: `6379` ✅
  - No authentication ✅

## YAML Syntax Fixes Applied

1. **catalog-service/application.yml**: Fixed duplicate `spring.data` section by merging MongoDB and Redis configurations into a single `spring.data` block.

## All Credentials Match ✅

All service configurations now match the docker-compose.yml credentials.
