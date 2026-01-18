package com.swifteats.tracking.service;

import com.swifteats.tracking.entity.DriverLocation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service for tracking driver locations using Redis Geospatial.
 * Handles high-throughput GPS data ingestion (2k events/sec peak).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TrackingService {
    private final RedisTemplate<String, String> redisTemplate;
    private static final String GEO_KEY_PREFIX = "driver:location:";
    private static final int TTL_SECONDS = 3600; // 1 hour

    /**
     * Updates driver location in Redis Geospatial store.
     * 
     * @param driverId Driver ID
     * @param latitude Latitude
     * @param longitude Longitude
     * @param orderId Optional order ID if driver is delivering
     */
    public void updateDriverLocation(String driverId, Double latitude, Double longitude, String orderId) {
        if (driverId == null || driverId.trim().isEmpty()) {
            throw new IllegalArgumentException("Driver ID cannot be null or empty");
        }
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Latitude and longitude cannot be null");
        }
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90");
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180");
        }
        
        try {
            String geoKey = GEO_KEY_PREFIX + "all";
            Point point = new Point(longitude, latitude); // Redis uses (lon, lat) format

            GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();
            geoOps.add(geoKey, point, driverId);

            // Set TTL on the key
            redisTemplate.expire(geoKey, java.time.Duration.ofSeconds(TTL_SECONDS));

            // Store additional metadata
            if (orderId != null && !orderId.trim().isEmpty()) {
                redisTemplate.opsForValue().set("driver:order:" + driverId, orderId, 
                        java.time.Duration.ofSeconds(TTL_SECONDS));
            }

            log.debug("Updated location for driver: {} at ({}, {})", driverId, latitude, longitude);
        } catch (Exception e) {
            log.error("Error updating driver location for driver {}: {}", driverId, e.getMessage(), e);
            throw new RuntimeException("Failed to update driver location", e);
        }
    }

    /**
     * Retrieves current location of a driver.
     * 
     * @param driverId Driver ID
     * @return Driver location or null if not found
     */
    public DriverLocation getDriverLocation(String driverId) {
        String geoKey = GEO_KEY_PREFIX + "all";
        GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();
        
        List<Point> points = geoOps.position(geoKey, driverId);
        if (points == null || points.isEmpty() || points.get(0) == null) {
            return null;
        }

        Point point = points.get(0);
        String orderId = redisTemplate.opsForValue().get("driver:order:" + driverId);

        return DriverLocation.builder()
                .driverId(driverId)
                .latitude(point.getY())
                .longitude(point.getX())
                .orderId(orderId)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Finds drivers within a radius of a given location.
     * 
     * @param latitude Center latitude
     * @param longitude Center longitude
     * @param radiusKm Radius in kilometers
     * @return List of driver IDs within radius
     */
    public List<String> findDriversNearby(Double latitude, Double longitude, Double radiusKm) {
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Latitude and longitude cannot be null");
        }
        if (radiusKm == null || radiusKm <= 0) {
            throw new IllegalArgumentException("Radius must be greater than 0");
        }
        
        try {
            String geoKey = GEO_KEY_PREFIX + "all";
            GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();
            Point center = new Point(longitude, latitude);
            Distance radius = new Distance(radiusKm, Metrics.KILOMETERS);
            Circle circle = new Circle(center, radius);

            GeoResults<RedisGeoCommands.GeoLocation<String>> results = geoOps.radius(geoKey, circle);

            if (results == null || results.getContent() == null) {
                return List.of();
            }

            return results.getContent().stream()
                    .map(result -> result.getContent().getName())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Error finding nearby drivers: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to find nearby drivers", e);
        }
    }

    /**
     * Calculates distance between two locations.
     * 
     * @param driverId Driver ID
     * @param latitude Target latitude
     * @param longitude Target longitude
     * @return Distance in kilometers
     */
    public Double getDistanceToLocation(String driverId, Double latitude, Double longitude) {
        if (driverId == null || driverId.trim().isEmpty()) {
            throw new IllegalArgumentException("Driver ID cannot be null or empty");
        }
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Latitude and longitude cannot be null");
        }
        
        try {
            String geoKey = GEO_KEY_PREFIX + "all";
            GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();
            
            // Get driver's current location
            List<Point> driverPoints = geoOps.position(geoKey, driverId);
            if (driverPoints == null || driverPoints.isEmpty() || driverPoints.get(0) == null) {
                log.debug("Driver {} not found in tracking", driverId);
                return null;
            }
            
            // Calculate distance using Redis by adding a temporary point to the same key
            Point targetPoint = new Point(longitude, latitude);
            String tempMember = "temp:" + System.currentTimeMillis();
            
            try {
                geoOps.add(geoKey, targetPoint, tempMember);
                Distance distance = geoOps.distance(geoKey, driverId, tempMember, Metrics.KILOMETERS);
                return distance != null ? distance.getValue() : null;
            } finally {
                geoOps.remove(geoKey, tempMember);
            }
        } catch (Exception e) {
            log.error("Error calculating distance for driver {}: {}", driverId, e.getMessage(), e);
            throw new RuntimeException("Failed to calculate distance", e);
        }
    }

    /**
     * Retrieves all active drivers.
     * 
     * @return Set of driver IDs
     */
    public Set<String> getAllActiveDrivers() {
        String geoKey = GEO_KEY_PREFIX + "all";
        // Use ZRANGE to get all members of the sorted set (geospatial data is stored as sorted set)
        Set<String> members = redisTemplate.opsForZSet().range(geoKey, 0, -1);
        return members != null ? members : Set.of();
    }

    /**
     * Removes driver from tracking (e.g., when driver goes offline).
     * 
     * @param driverId Driver ID
     */
    public void removeDriver(String driverId) {
        String geoKey = GEO_KEY_PREFIX + "all";
        GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();
        geoOps.remove(geoKey, driverId);
        redisTemplate.delete("driver:order:" + driverId);
        log.info("Removed driver from tracking: {}", driverId);
    }
}
