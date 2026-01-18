package com.swifteats.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Event published when a driver's GPS location is updated.
 * Used by tracking-service for real-time location tracking.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationUpdateEvent implements Serializable {
    private String driverId;
    private String orderId; // Optional, if driver is delivering an order
    private Double latitude;
    private Double longitude;
    private LocalDateTime timestamp;
}
