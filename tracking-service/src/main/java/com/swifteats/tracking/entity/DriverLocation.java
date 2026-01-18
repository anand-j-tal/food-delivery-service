package com.swifteats.tracking.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Driver location entity for tracking GPS coordinates.
 * Stored in Redis using Geospatial data structures.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverLocation {
    private String driverId;
    private String orderId; // Optional, if driver is delivering an order
    private Double latitude;
    private Double longitude;
    private LocalDateTime timestamp;
    private Double speed; // km/h
    private Double heading; // degrees (0-360)
}
