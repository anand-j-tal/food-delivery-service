package com.swifteats.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Event published when an order status is updated.
 * Used for tracking and notification purposes across services.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusUpdatedEvent implements Serializable {
    private String orderId;
    private String previousStatus;
    private String newStatus;
    private LocalDateTime updatedAt;
    private String driverId; // Optional, present when order is assigned to driver
}
