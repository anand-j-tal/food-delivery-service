package com.swifteats.simulation.service;

import com.swifteats.common.dto.LocationDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for simulating GPS location updates.
 * Orchestrates 50 drivers sending GPS updates every 5 seconds (10 events/sec total).
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Order(3) // Run after OrderSimulator
public class GPSSimulator implements CommandLineRunner {
    private final RedisTemplate<String, String> redisTemplate;
    private final RestTemplate restTemplate = new RestTemplate();
    private final Random random = new Random();

    @Value("${simulation.enabled:false}")
    private boolean simulationEnabled;

    @Value("${simulation.gps.enabled:true}")
    private boolean gpsEnabled;

    @Value("${simulation.gps.update-interval-seconds:5}")
    private int updateIntervalSeconds;

    @Value("${services.tracking-service:http://localhost:8083}")
    private String trackingServiceUrl;

    // Store driver locations and movement vectors
    private final Map<String, DriverState> driverStates = new ConcurrentHashMap<>();
    private final List<String> driverIds = new ArrayList<>();

    // Mumbai area bounds for realistic simulation
    private static final double MUMBAI_CENTER_LAT = 19.0760;
    private static final double MUMBAI_CENTER_LON = 72.8777;
    private static final double BOUNDS_RADIUS = 0.1; // ~11km radius

    @Override
    public void run(String... args) {
        if (!simulationEnabled || !gpsEnabled) {
            return;
        }

        log.info("Starting GPS simulation...");
        initializeDrivers();
        log.info("GPS simulation initialized with {} drivers. Updates every {} seconds.", 
                driverIds.size(), updateIntervalSeconds);
    }

    /**
     * Initializes drivers from Redis and sets up their initial states.
     */
    private void initializeDrivers() {
        Set<String> keys = redisTemplate.keys("driver:profile:*");
        if (keys == null || keys.isEmpty()) {
            log.warn("No drivers found in Redis. Please run bootstrap first.");
            return;
        }

        for (String key : keys) {
            String driverId = key.replace("driver:profile:", "");
            driverIds.add(driverId);

            // Initialize random location in Mumbai area
            double lat = MUMBAI_CENTER_LAT + (random.nextDouble() - 0.5) * BOUNDS_RADIUS;
            double lon = MUMBAI_CENTER_LON + (random.nextDouble() - 0.5) * BOUNDS_RADIUS;

            // Random movement vector (speed and direction)
            double speed = 0.0001 + random.nextDouble() * 0.0002; // ~0.01-0.03 km per update
            double heading = random.nextDouble() * 360; // 0-360 degrees

            driverStates.put(driverId, new DriverState(lat, lon, speed, heading));
        }

        log.info("Initialized {} drivers for GPS simulation", driverIds.size());
    }

    /**
     * Scheduled task to update all driver locations.
     * Runs every 5 seconds (configurable).
     */
    @Scheduled(fixedDelayString = "${simulation.gps.update-interval-seconds:5}000")
    public void updateAllDriverLocations() {
        if (!simulationEnabled || !gpsEnabled || driverIds.isEmpty()) {
            return;
        }

        int updated = 0;
        for (String driverId : driverIds) {
            try {
                DriverState state = driverStates.get(driverId);
                if (state == null) {
                    continue;
                }

                // Update location based on movement vector
                updateDriverLocation(driverId, state);
                updated++;
            } catch (Exception e) {
                log.error("Failed to update location for driver: {}", driverId, e);
            }
        }

        if (updated > 0) {
            log.debug("Updated GPS locations for {} drivers", updated);
        }
    }

    /**
     * Updates a single driver's location and sends to tracking service.
     */
    private void updateDriverLocation(String driverId, DriverState state) {
        // Calculate new position based on speed and heading
        double latDelta = state.speed * Math.cos(Math.toRadians(state.heading));
        double lonDelta = state.speed * Math.sin(Math.toRadians(state.heading));

        state.latitude += latDelta;
        state.longitude += lonDelta;

        // Keep within Mumbai bounds (bounce back if out of bounds)
        if (Math.abs(state.latitude - MUMBAI_CENTER_LAT) > BOUNDS_RADIUS) {
            state.heading = (state.heading + 180) % 360; // Reverse direction
        }
        if (Math.abs(state.longitude - MUMBAI_CENTER_LON) > BOUNDS_RADIUS) {
            state.heading = (state.heading + 180) % 360; // Reverse direction
        }

        // Occasionally change direction (simulate turns)
        if (random.nextDouble() < 0.1) {
            state.heading = (state.heading + random.nextDouble() * 60 - 30) % 360;
        }

        // Send to tracking service
        LocationDTO locationDTO = LocationDTO.builder()
                .driverId(driverId)
                .latitude(state.latitude)
                .longitude(state.longitude)
                .build();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<LocationDTO> request = new HttpEntity<>(locationDTO, headers);

        try {
            restTemplate.postForEntity(
                    trackingServiceUrl + "/api/tracking/location", request, Void.class);
        } catch (Exception e) {
            log.debug("Failed to send location update for driver: {}", driverId);
        }
    }

    /**
     * Internal class to track driver movement state.
     */
    private static class DriverState {
        double latitude;
        double longitude;
        double speed; // km per update interval
        double heading; // degrees (0-360)

        DriverState(double latitude, double longitude, double speed, double heading) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.speed = speed;
            this.heading = heading;
        }
    }
}
