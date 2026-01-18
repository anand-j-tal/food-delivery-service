package com.swifteats.tracking.controller;

import com.swifteats.common.dto.LocationDTO;
import com.swifteats.tracking.entity.DriverLocation;
import com.swifteats.tracking.service.TrackingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

/**
 * REST controller for GPS tracking endpoints.
 * Handles high-throughput location updates (2k events/sec peak).
 */
@RestController
@RequestMapping("/api/tracking")
@RequiredArgsConstructor
public class TrackingController {
    private final TrackingService trackingService;

    @PostMapping("/location")
    public ResponseEntity<Void> updateLocation(@Valid @RequestBody LocationDTO locationDTO) {
        trackingService.updateDriverLocation(
                locationDTO.getDriverId(),
                locationDTO.getLatitude(),
                locationDTO.getLongitude(),
                locationDTO.getOrderId());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<DriverLocation> getDriverLocation(@PathVariable String driverId) {
        DriverLocation location = trackingService.getDriverLocation(driverId);
        if (location == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(location);
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<String>> findNearbyDrivers(
            @RequestParam(value = "latitude", required = true) Double latitude,
            @RequestParam(value = "longitude", required = true) Double longitude,
            @RequestParam(value = "radiusKm", defaultValue = "5.0") Double radiusKm) {
        if (latitude == null || longitude == null) {
            return ResponseEntity.badRequest().build();
        }
        List<String> drivers = trackingService.findDriversNearby(latitude, longitude, radiusKm);
        return ResponseEntity.ok(drivers);
    }

    @GetMapping("/distance")
    public ResponseEntity<Double> getDistance(
            @RequestParam(value = "driverId", required = true) String driverId,
            @RequestParam(value = "latitude", required = true) Double latitude,
            @RequestParam(value = "longitude", required = true) Double longitude) {
        if (driverId == null || latitude == null || longitude == null) {
            return ResponseEntity.badRequest().build();
        }
        Double distance = trackingService.getDistanceToLocation(driverId, latitude, longitude);
        if (distance == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(distance);
    }

    @GetMapping("/drivers")
    public ResponseEntity<Set<String>> getAllActiveDrivers() {
        Set<String> drivers = trackingService.getAllActiveDrivers();
        return ResponseEntity.ok(drivers);
    }

    @DeleteMapping("/driver/{driverId}")
    public ResponseEntity<Void> removeDriver(@PathVariable String driverId) {
        trackingService.removeDriver(driverId);
        return ResponseEntity.ok().build();
    }
}
