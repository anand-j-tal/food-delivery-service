package com.swifteats.tracking.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Driver entity for simulation and tracking.
 * Stored in Redis for fast access.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Driver {
    private String id;
    private String name;
    private String phone;
    private String vehicleNumber;
    private Boolean isAvailable;
    private String currentOrderId; // Optional
}
